package com.emsi.playpass.service;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.entity.*;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.exception.ErreurMetier;
import com.emsi.playpass.mapper.ReservationMapper;
import com.emsi.playpass.repository.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static com.emsi.playpass.enums.StatutReservation.*;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional(isolation=Isolation.READ_COMMITTED)
public class ReservationService {
    private final ReservationRepository repository;
    private final DisponibiliteService disponibilite;

    private final PartieRepository parties;

    public ReservationService(ReservationRepository repository, DisponibiliteService disponibilite, PartieRepository parties) {
        this.parties = parties;
        this.repository = repository;
        this.disponibilite = disponibilite;
    }

    private ErreurMetier absente() {
        return new ErreurMetier(NOT_FOUND, null, "La réservation demandée est introuvable.");
    }

    @Transactional(readOnly=true)
    public ReservationResponse lire(long id) {
        return ReservationMapper.reponse(repository.findById(id).orElseThrow(this::absente), disponibilite.maintenant(), parties.existsByReservationId(id));
    }

    @Transactional(readOnly=true)
    public List<ReservationResponse> liste(LocalDate date, TypeActivite type, Long posteId,
            StatutReservation statut, String nom, String telephone, boolean prochaines) {
        var instant = disponibilite.maintenant();
        var debut = date == null ? null : date.atStartOfDay();
        var liste = repository.chercher(debut, debut == null ? null : debut.plusDays(1), prochaines ? instant : null,
            type, posteId, prochaines ? CONFIRMEE : statut, nom.trim(), telephone.trim(),
            prochaines ? Pageable.ofSize(5) : Pageable.unpaged());
        if (liste.isEmpty()) return List.of();
        var utilisees = parties.reservationsUtilisees(liste.stream().map(Reservation::getId).toList());
        return liste.stream()
            .map(r -> ReservationMapper.reponse(r, instant, utilisees.contains(r.getId()))).toList();
    }

    @Transactional(readOnly=true)
    public ReservationStatistiquesResponse statistiques(LocalDate date) {
        if (date == null) date = disponibilite.maintenant().toLocalDate();
        var statuts = repository.statuts(date.atStartOfDay(), date.plusDays(1).atStartOfDay());
        return new ReservationStatistiquesResponse(statuts.size(), Collections.frequency(statuts, CONFIRMEE),
            Collections.frequency(statuts, EN_ATTENTE), Collections.frequency(statuts, ANNULEE));
    }

    private Reservation verrouiller(long id, Long version) {
        var r = repository.verrouiller(id).orElseThrow(this::absente);
        if (version != null && !version.equals(r.getVersion()))
            throw new ErreurMetier(CONFLICT, null, "Cette réservation a changé. Rouvrez sa fiche avant de continuer.");
        return r;
    }

    private void verifierModifiable(Reservation r) {
        if (parties.existsByReservationId(r.getId()))
            throw new ErreurMetier(CONFLICT, null, "Une partie a déjà démarré sur cette réservation. Elle ne peut plus être modifiée ou annulée.");
        if (r.getStatut() == ANNULEE || !r.getDateHeureFin().isAfter(disponibilite.maintenant()))
            throw new ErreurMetier(CONFLICT, null, "Une réservation annulée ou passée est en lecture seule.");
    }

    public ReservationResponse creer(ReservationRequest d) {
        if (d.statut() == ANNULEE)
            throw new ErreurMetier(BAD_REQUEST, "statut", "Impossible de créer une réservation annulée.");
        var r = new Reservation();
        var p = disponibilite.verrouiller(d.posteId());
        r.setStatut(d.statut() == null ? EN_ATTENTE : d.statut());
        r.setDateCreation(disponibilite.maintenant());
        return appliquer(r, d, p);
    }

    public ReservationResponse modifier(long id, ReservationRequest d) {
        var r = verrouiller(id, d.version());
        var p = disponibilite.verrouillerPostes(r.getPoste().getId(), d.posteId());
        verifierModifiable(r);
        if (d.statut() != null && d.statut() != r.getStatut())
            throw new ErreurMetier(BAD_REQUEST, "statut", "Utilisez l’action de confirmation ou d’annulation.");
        return appliquer(r, d, p);
    }

    private ReservationResponse appliquer(Reservation r, ReservationRequest d, Poste p) {
        var fin = disponibilite.verifier(p, d.dateHeureDebut(), d.dureeMinutes(), d.nombreJoueurs(), r.getId());
        ReservationMapper.appliquer(r, d, p, fin);
        return enregistrer(r);
    }

    public ReservationResponse confirmer(long id, Long version) {
        var r = verrouiller(id, version);
        var p = disponibilite.verrouiller(r.getPoste().getId());
        verifierModifiable(r);
        if (r.getStatut() == CONFIRMEE) return ReservationMapper.reponse(r, disponibilite.maintenant(), false);
        int duree = Math.toIntExact(Duration.between(r.getDateHeureDebut(), r.getDateHeureFin()).toMinutes());
        disponibilite.verifier(p, r.getDateHeureDebut(), duree, r.getNombreJoueurs(), id);
        r.setStatut(CONFIRMEE);
        return enregistrer(r);
    }

    public ReservationResponse annuler(long id, Long version) {
        var r = verrouiller(id, version);
        disponibilite.verrouiller(r.getPoste().getId());
        verifierModifiable(r);
        r.setStatut(ANNULEE);
        r.setDateAnnulation(disponibilite.maintenant());
        return enregistrer(r);
    }

    private ReservationResponse enregistrer(Reservation r) {
        var maintenant = disponibilite.maintenant();
        r.setDateModification(maintenant);
        return ReservationMapper.reponse(repository.saveAndFlush(r), maintenant, false);
    }
}
