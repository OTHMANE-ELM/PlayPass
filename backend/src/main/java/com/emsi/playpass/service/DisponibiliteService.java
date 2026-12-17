package com.emsi.playpass.service;

import com.emsi.playpass.entity.Poste;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.dto.DisponibiliteResponse;
import com.emsi.playpass.exception.ErreurMetier;
import com.emsi.playpass.repository.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.http.HttpStatus.*;

@Service
public class DisponibiliteService {
    private final PosteRepository postes;
    private final ReservationRepository reservations;
    private final Clock horloge;
    private final PartieRepository parties;
    private final DecisionPartieRepository decisions;

    public DisponibiliteService(PosteRepository postes, ReservationRepository reservations, Clock horloge, PartieRepository parties,
                                DecisionPartieRepository decisions) {
        this.decisions = decisions;
        this.parties = parties;
        this.postes = postes;
        this.reservations = reservations;
        this.horloge = horloge;
    }

    LocalDateTime maintenant() {
        return LocalDateTime.now(horloge).truncatedTo(ChronoUnit.MICROS);
    }

    Poste verrouiller(long id) {
        return postes.verrouiller(id).orElseThrow(() ->
            new ErreurMetier(NOT_FOUND, "posteId", "Le poste demandé est introuvable."));
    }

    Poste verrouillerPostes(long ancien, long cible) {
        // Deux changements inverses doivent toujours prendre les verrous dans le même ordre.
        Poste premier = verrouiller(Math.min(ancien, cible));
        if (ancien == cible) return premier;
        Poste second = verrouiller(Math.max(ancien, cible));
        return cible < ancien ? premier : second;
    }

    record EtatSalle(Set<Long> occupes, Set<Long> reserves) {
        Statut statut(Poste poste) {
            if (occupes.contains(poste.getId())) return Statut.OCCUPE;
            if (poste.getEtatTechnique() == EtatTechnique.HORS_SERVICE) return Statut.HORS_SERVICE;
            return reserves.contains(poste.getId()) ? Statut.RESERVE : Statut.LIBRE;
        }
    }

    EtatSalle etatSalle() {
        return new EtatSalle(parties.occupes(), reserves(maintenant()));
    }

    Set<Long> reserves(LocalDateTime instant) {
        // Une microseconde correspond à la précision de DATETIME(6).
        return blocages(instant, instant.plusNanos(1000), null, null);
    }

    Set<Long> blocages(LocalDateTime debut, LocalDateTime fin, Long reservationExclue, Long transfertExclu) {
        var postesBloques = new HashSet<>(reservations.conflits(debut, fin, reservationExclue, null));
        postesBloques.addAll(decisions.conflits(debut, fin, transfertExclu));
        return postesBloques;
    }

    LocalDateTime calculerFin(LocalDateTime debut, int duree, int joueurs) {
        if (debut == null || debut.isBefore(maintenant()) || debut.getYear() > 9999
                || debut.getNano() % 1000 != 0 || horloge.getZone().getRules().getValidOffsets(debut).isEmpty())
            throw new ErreurMetier(BAD_REQUEST, "dateHeureDebut", "Choisissez un horaire valide à venir.");
        if (duree <= 0) throw new ErreurMetier(BAD_REQUEST, "dureeMinutes", "La durée doit être positive.");
        if (joueurs <= 0) throw new ErreurMetier(BAD_REQUEST, "nombreJoueurs", "Il faut au moins un joueur.");
        var fin = debut.plusMinutes(duree);
        if (!fin.isAfter(debut) || fin.getYear() > 9999 || horloge.getZone().getRules().getValidOffsets(fin).isEmpty())
            throw new ErreurMetier(BAD_REQUEST, "dureeMinutes", "L’heure de fin est invalide.");
        return fin;
    }

    String incompatibilite(Poste p, int joueurs) {
        if (p.getEtatTechnique() == EtatTechnique.HORS_SERVICE) return "Hors service";
        if (p.getType() == TypeActivite.PS5 && joueurs > p.getNombreManettes())
            return "Cette console dispose de %d manette%s. Vous ne pouvez pas réserver pour %d joueurs simultanés."
                .formatted(p.getNombreManettes(), p.getNombreManettes()==1 ? "" : "s", joueurs);
        return null;
    }

    LocalDateTime verifier(Poste p, LocalDateTime debut, int duree, int joueurs, Long exclure) {
        var fin = calculerFin(debut, duree, joueurs);
        String motif = incompatibilite(p, joueurs);
        if (motif != null) {
            if (p.getEtatTechnique() == EtatTechnique.HORS_SERVICE)
                throw new ErreurMetier(CONFLICT, "posteId", "Ce poste est hors service.");
            throw new ErreurMetier(BAD_REQUEST, "nombreJoueurs", motif);
        }
        if (!parties.indisponibles(maintenant(), debut, p.getId()).isEmpty())
            throw new ErreurMetier(CONFLICT, "posteId", "Une partie en cours ou en dépassement empêche cette réservation.");
        if (decisions.conflits(debut, fin, null).contains(p.getId()))
            throw new ErreurMetier(CONFLICT, "posteId", "Ce créneau est réservé pour un transfert de partie.");
        if (!reservations.conflits(debut, fin, exclure, p.getId()).isEmpty())
            throw new ErreurMetier(CONFLICT, "posteId",
                "Ce créneau est déjà réservé. Choisissez un autre horaire ou un autre poste.");
        return fin;
    }

    @Transactional(readOnly=true)
    public List<DisponibiliteResponse> rechercher(TypeActivite type, LocalDateTime debut, int duree,
                                                  int joueurs, Long reservationId) {
        var fin = calculerFin(debut, duree, joueurs);
        var occupes = parties.indisponibles(maintenant(), debut, null);
        var transferts = decisions.conflits(debut, fin, null);
        var conflits = reservations.conflits(debut, fin, reservationId, null);
        return postes.findByNomContainingIgnoreCaseOrderById("").stream()
            .filter(p -> p.getType() == type)
            .map(p -> {
                String motif = incompatibilite(p, joueurs);
                if (motif == null && occupes.contains(p.getId())) motif = "Partie en cours ou en dépassement";
                if (motif == null && transferts.contains(p.getId())) motif = "Transfert prévu";
                if (motif == null && conflits.contains(p.getId())) motif = "Déjà réservé";
                return new DisponibiliteResponse(p.getId(), p.getNom(), p.getNombreManettes(), motif==null, motif);
            }).toList();
    }

    void verifierSuppression(long id) {
        if (parties.existsByPosteId(id) || decisions.existsBySourceIdOrDestinationId(id,id))
            throw new ErreurMetier(CONFLICT, null, "Ce poste est lié à une partie. Sa suppression est impossible pour préserver l’historique.");
        if (reservations.existsByPosteId(id))
            throw new ErreurMetier(CONFLICT, null,
                "Ce poste possède un historique de réservations. Mettez-le hors service après avoir traité les réservations confirmées.");
    }

    void proteger(Poste p, EtatTechnique etat, TypeActivite type, Integer manettes) {
        var joueurs = parties.joueursActifs(p.getId());
        if (joueurs.isPresent() && (etat == EtatTechnique.HORS_SERVICE || type != p.getType()
                || (type == TypeActivite.PS5 && manettes < joueurs.get())))
            throw new ErreurMetier(CONFLICT, null, "Cette modification est incompatible avec la partie en cours.");
        Integer transfert = decisions.joueursMax(p.getId(), maintenant());
        if (transfert != null && (etat == EtatTechnique.HORS_SERVICE || type != p.getType()
                || (type == TypeActivite.PS5 && manettes < transfert)))
            throw new ErreurMetier(CONFLICT, null, "Cette modification est incompatible avec un transfert prévu.");
        Integer max = reservations.joueursMax(p.getId(), maintenant());
        if (max == null) return;
        if (etat == EtatTechnique.HORS_SERVICE || p.getType() != type)
            throw new ErreurMetier(CONFLICT, null,
                "Ce poste a des réservations confirmées en cours ou à venir. Annulez-les ou réaffectez-les avant ce changement.");
        if (type == TypeActivite.PS5 && manettes < max)
            throw new ErreurMetier(CONFLICT, "nombreManettes",
                "Une réservation confirmée nécessite au moins " + max + " manettes.");
    }
}
