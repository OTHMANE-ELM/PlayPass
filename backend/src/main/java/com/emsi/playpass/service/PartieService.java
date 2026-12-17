package com.emsi.playpass.service;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.entity.*;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.exception.ErreurMetier;
import com.emsi.playpass.mapper.PartieMapper;
import com.emsi.playpass.repository.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional(isolation=Isolation.READ_COMMITTED)
public class PartieService {
    private final PartieRepository parties;
    private final ReservationRepository reservations;
    private final DisponibiliteService disponibilite;

    private final DecisionPartieRepository decisions;
    private final ProlongationService prolongations;

    private final TarificationService tarifs;
    private final ReglementRepository reglements;

    public PartieService(PartieRepository parties, ReservationRepository reservations, DisponibiliteService disponibilite,
                         DecisionPartieRepository decisions, ProlongationService prolongations,
                         TarificationService tarifs, ReglementRepository reglements) {
        this.tarifs = tarifs;
        this.reglements = reglements;
        this.decisions = decisions;
        this.prolongations = prolongations;
        this.parties = parties;
        this.reservations = reservations;
        this.disponibilite = disponibilite;
    }

    public PartieResponse demarrer(PartieRequest demande) {
        Poste poste = disponibilite.verrouiller(demande.posteId());
        LocalDateTime debut = disponibilite.maintenant();
        LocalDateTime fin = debut.plusMinutes(demande.dureeMinutes());
        if (fin.getYear() > 9999)
            throw new ErreurMetier(BAD_REQUEST, "dureeMinutes", "La durée dépasse la plage de dates autorisée.");
        verifierPoste(poste, demande.nombreJoueurs());
        verifierTransfert(poste, debut, fin);
        if (!reservations.conflits(debut, fin, null, poste.getId()).isEmpty())
            throw new ErreurMetier(CONFLICT, "posteId", "La durée demandée chevauche une réservation confirmée.");
        return creer(new Partie(poste, null, debut, fin, demande.nombreJoueurs()));
    }

    public PartieResponse demarrerReservation(long id) {
        // Même ordre que pour une modification : réservation, puis poste.
        Reservation r = reservations.verrouiller(id).orElseThrow(() ->
            new ErreurMetier(NOT_FOUND, null, "La réservation est introuvable."));
        Poste poste = disponibilite.verrouiller(r.getPoste().getId());
        LocalDateTime debut = disponibilite.maintenant();
        if (parties.existsByReservationId(id))
            throw new ErreurMetier(CONFLICT, null, "Cette réservation a déjà donné lieu à une partie.");
        if (r.getStatut() != StatutReservation.CONFIRMEE)
            throw new ErreurMetier(CONFLICT, null, "Seule une réservation confirmée permet de démarrer une partie.");
        if (debut.isBefore(r.getDateHeureDebut()) || !debut.isBefore(r.getDateHeureFin()))
            throw new ErreurMetier(CONFLICT, null, "Le créneau de cette réservation n’est pas en cours.");
        verifierPoste(poste, r.getNombreJoueurs());
        verifierTransfert(poste, debut, r.getDateHeureFin());
        return creer(new Partie(poste, r, debut, r.getDateHeureFin(), r.getNombreJoueurs()));
    }

    private void verifierTransfert(Poste poste, LocalDateTime debut, LocalDateTime fin) {
        if (decisions.conflits(debut, fin, null).contains(poste.getId()))
            throw new ErreurMetier(CONFLICT, "posteId", "Ce créneau est réservé pour un transfert de partie.");
    }

    private void verifierPoste(Poste poste, int joueurs) {
        if (parties.joueursActifs(poste.getId()).isPresent())
            throw new ErreurMetier(CONFLICT, "posteId", "Ce poste est encore occupé. Clôturez la partie précédente avant de démarrer.");
        String motif = disponibilite.incompatibilite(poste, joueurs);
        if (motif != null)
            throw new ErreurMetier(CONFLICT, "posteId", poste.getEtatTechnique()==EtatTechnique.HORS_SERVICE
                ? "Ce poste est hors service." : motif);
    }

    private PartieResponse creer(Partie partie) {
        parties.saveAndFlush(partie);
        return PartieMapper.reponse(partie, disponibilite.maintenant(), false);
    }

    private ErreurMetier absente() {
        return new ErreurMetier(NOT_FOUND, null, "La partie demandée est introuvable.");
    }

    public PartieResponse cloturer(long id) {
        var verrou = prolongations.verrouillerPourCloture(id);
        var instant = disponibilite.maintenant();
        var decision = verrou.decision();
        if (decision != null && decision.enAttente(instant)) decision.traiter(false, instant);
        var partie = verrou.partie();
        if (partie.getStatut() == StatutPartie.EN_COURS)
            partie.cloturer(instant, tarifs.calculer(partie.getTarifHoraire(), partie.getDebutReel(), instant));
        return PartieMapper.reponse(partie, instant, false, decision, reglements.existsByPartieId(id));
    }

    @Transactional(readOnly=true)
    public PartieResponse lire(long id) {
        var partie = parties.findById(id).orElseThrow(this::absente);
        var instant = disponibilite.maintenant();
        return PartieMapper.reponse(partie, instant, disponibilite.reserves(instant).contains(partie.getPoste().getId()),
            decisions.findFirstByPartieIdOrderByIdDesc(id).orElse(null), reglements.existsByPartieId(id));
    }

    @Transactional(readOnly=true)
    public List<PartieResponse> liste(StatutPartie statut) {
        var liste = parties.lister(statut);
        var instant = disponibilite.maintenant();
        Set<Long> reserves = statut == StatutPartie.TERMINEE ? Set.of() : disponibilite.reserves(instant);
        if (liste.isEmpty()) return List.of();
        var dernieres = new HashMap<Long, DecisionPartie>();
        var ids = liste.stream().map(Partie::getId).toList();
        Set<Long> payees = statut == StatutPartie.EN_COURS ? Set.of() : reglements.payees(ids);
        decisions.dernieres(ids)
            .forEach(d -> dernieres.put(d.getPartie().getId(), d));
        return liste.stream().map(p -> PartieMapper.reponse(p, instant, reserves.contains(p.getPoste().getId()),
            dernieres.get(p.getId()), payees.contains(p.getId()))).toList();
    }
}
