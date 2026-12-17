package com.emsi.playpass.service;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.entity.*;
import com.emsi.playpass.enums.StatutPartie;
import com.emsi.playpass.exception.ErreurMetier;
import com.emsi.playpass.mapper.EncaissementMapper;
import com.emsi.playpass.repository.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.TreeSet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional(readOnly=true)
public class EncaissementService {
    private final PartieRepository parties;
    private final ReglementRepository reglements;
    private final DisponibiliteService salle;
    private final TarificationService tarifs;

    public EncaissementService(PartieRepository parties, ReglementRepository reglements, DisponibiliteService salle, TarificationService tarifs) {
        this.tarifs = tarifs;
        this.parties = parties;
        this.reglements = reglements;
        this.salle = salle;
    }

    private ErreurMetier absente() {
        return new ErreurMetier(NOT_FOUND, "partieId", "La partie demandée est introuvable.");
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public EncaissementResponse encaisser(ReglementRequest demande) {
        Partie p = parties.verrouiller(demande.partieId()).orElseThrow(this::absente);
        verifierImpayee(p, reglements.existsByPartieId(p.getId()));
        var r = new Reglement(p, demande.modePaiement(), salle.maintenant());
        return EncaissementMapper.de(p, reglements.saveAndFlush(r));
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public ReglementGroupeResponse encaisserGroupe(ReglementGroupeRequest demande) {
        var ids = new TreeSet<>(demande.partieIds());
        if (ids.size() != demande.partieIds().size())
            throw new ErreurMetier(BAD_REQUEST, "partieIds", "Une partie est présente plusieurs fois.");

        // Même verrou que le paiement individuel, toujours par identifiant croissant.
        var groupe = ids.stream().map(id -> parties.verrouiller(id).orElseThrow(this::absente)).toList();
        var instant = salle.maintenant();
        var payees = reglements.payees(ids);
        var total = BigDecimal.ZERO;
        for (var p : groupe) {
            verifierImpayee(p, payees.contains(p.getId()));
            if (p.getFinReelle() == null || !p.getFinReelle().toLocalDate().equals(instant.toLocalDate()))
                throw new ErreurMetier(CONFLICT, null, "La sélection contient une partie hors de la journée en cours.");
            var montant = tarifs.calculer(p.getTarifHoraire(), p.getDebutReel(), p.getFinReelle());
            if (montant.compareTo(p.getMontant()) != 0)
                throw new ErreurMetier(CONFLICT, null, "Le montant de la partie " + p.getId() + " est à vérifier.");
            total = total.add(montant);
        }
        if (total.compareTo(demande.totalAttendu()) != 0)
            throw new ErreurMetier(CONFLICT, null, "Le total a changé. Vérifiez la sélection.");
        reglements.saveAllAndFlush(groupe.stream()
            .map(p -> new Reglement(p, demande.modePaiement(), instant)).toList());
        return new ReglementGroupeResponse(groupe.size(), total);
    }

    private void verifierImpayee(Partie p, boolean payee) {
        if (p.getStatut() != StatutPartie.TERMINEE)
            throw new ErreurMetier(CONFLICT, null, "Clôturez la partie avant de l’encaisser.");
        if (payee)
            throw new ErreurMetier(CONFLICT, null, "Cette partie a déjà été réglée.");
        if (p.getMontant() == null)
            throw new ErreurMetier(CONFLICT, null, "Données historiques insuffisantes. Vérifiez cette partie.");
    }

    public EncaissementResponse detail(long id) {
        var p = parties.findById(id).orElseThrow(this::absente);
        return EncaissementMapper.de(p, reglements.findByPartieId(id).orElse(null));
    }

    public List<EncaissementResponse> enAttente() {
        return reglements.impayees().stream().map(p -> EncaissementMapper.de(p,null)).toList();
    }

    private String texte(String valeur) { return valeur == null ? "" : valeur.strip(); }

    public List<EncaissementResponse> historique(FiltreReglements f) {
        var debut = f.dateDebut();
        var fin = f.dateFin();
        if (debut != null && fin != null && fin.isBefore(debut))
            throw new ErreurMetier(BAD_REQUEST, "dateFin", "La fin doit suivre la date de début.");
        if ((debut != null && (debut.getYear()<1000 || debut.getYear()>9999))
                || (fin != null && (fin.getYear()<1000 || fin.getYear()>9999)))
            throw new ErreurMetier(BAD_REQUEST, null, "Les dates saisies sont hors limites.");
        return reglements.chercher(debut == null ? null : debut.atStartOfDay(),
            fin == null || fin.equals(java.time.LocalDate.of(9999,12,31)) ? null : fin.plusDays(1).atStartOfDay(),
            f.activite(), f.posteId(), f.modePaiement(), texte(f.nomClient()), texte(f.reference()))
            .stream().map(r -> EncaissementMapper.de(r.getPartie(),r)).toList();
    }
}
