package com.emsi.playpass.service;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.entity.Poste;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.exception.ErreurMetier;
import com.emsi.playpass.mapper.PosteMapper;
import com.emsi.playpass.repository.PosteRepository;
import java.util.List;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional(isolation=Isolation.READ_COMMITTED)
public class PosteService {
    private final PosteRepository repository;

    private final DisponibiliteService disponibilite;

    public PosteService(PosteRepository repository, DisponibiliteService disponibilite) {
        this.disponibilite = disponibilite;
        this.repository = repository;
    }

    private Poste trouver(long id) {
        return repository.findById(id).orElseThrow(() ->
            new ErreurMetier(NOT_FOUND, null, "Le poste demandé est introuvable."));
    }

    @Transactional(readOnly=true)
    public PosteResponse lire(long id) {
        return reponse(trouver(id));
    }

    @Transactional(readOnly=true)
    public List<PosteResponse> liste(TypeActivite type, EtatTechnique etat, String recherche) {
        var salle = disponibilite.etatSalle();
        return repository.findByNomContainingIgnoreCaseOrderById(recherche.trim().replaceAll("(?U)\\s+", " "))
            .stream()
            .filter(p -> type == null || p.getType() == type)
            .filter(p -> etat == null || p.getEtatTechnique() == etat)
            .map(p -> PosteMapper.reponse(p, salle.statut(p))).toList();
    }

    private PosteResponse reponse(Poste p) {
        return PosteMapper.reponse(p, disponibilite.etatSalle().statut(p));
    }

    public PosteResponse creer(PosteRequest r) {
        return enregistrer(new Poste(), r);
    }

    public PosteResponse modifier(long id, PosteRequest r) {
        return enregistrer(disponibilite.verrouiller(id), r);
    }

    private PosteResponse enregistrer(Poste p, PosteRequest r) {
        if (repository.findByNomIgnoreCase(r.nom()).filter(a -> !a.getId().equals(p.getId())).isPresent())
            throw new ErreurMetier(CONFLICT, "nom", "Un poste portant ce nom existe déjà.");
        if (r.type() == TypeActivite.PS5 && (r.nombreManettes() == null || r.nombreManettes() < 1))
            throw new ErreurMetier(BAD_REQUEST, "nombreManettes", "Une console PS5 doit disposer d’au moins une manette.");
        // En quittant le type PS5, le mapper efface la valeur précédente.
        if (r.type() != TypeActivite.PS5 && p.getType() != TypeActivite.PS5 && r.nombreManettes() != null)
            throw new ErreurMetier(BAD_REQUEST, "nombreManettes", "Seules les PS5 acceptent des manettes.");
        if (p.getId() != null)
            disponibilite.proteger(p, r.etatTechnique(), r.type(), r.nombreManettes());
        PosteMapper.appliquer(p, r);
        return reponse(repository.saveAndFlush(p));
    }

    public PosteResponse changerEtat(long id, EtatTechnique etat) {
        Poste p = disponibilite.verrouiller(id);
        disponibilite.proteger(p, etat, p.getType(), p.getNombreManettes());
        p.setEtatTechnique(etat);
        return reponse(repository.saveAndFlush(p));
    }

    public void supprimer(long id) {
        Poste p = disponibilite.verrouiller(id);
        disponibilite.verifierSuppression(id);
        repository.delete(p);
        repository.flush();
    }

    @Transactional(readOnly=true)
    public Statistiques statistiques() {
        var salle = disponibilite.etatSalle();
        long libres = 0, bloques = 0, occupes = 0, horsService = 0, billards = 0, babyFoots = 0, ps5 = 0;
        var postes = repository.findAll();
        for (Poste p : postes) {
            switch (salle.statut(p)) {
                case LIBRE -> libres++;
                case RESERVE -> bloques++;
                case OCCUPE -> occupes++;
                case HORS_SERVICE -> horsService++;
            }
            switch (p.getType()) {
                case BILLARD -> billards++;
                case BABY_FOOT -> babyFoots++;
                case PS5 -> ps5++;
            }
        }
        return new Statistiques(postes.size(), libres, bloques, occupes, horsService, billards, babyFoots, ps5);
    }
}
