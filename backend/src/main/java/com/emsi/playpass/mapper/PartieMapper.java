package com.emsi.playpass.mapper;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.entity.*;
import java.time.*;
import com.emsi.playpass.enums.StatutPaiement;

public class PartieMapper {
    public static PartieResponse reponse(Partie p, LocalDateTime instant, boolean reservationActuelle) {
        return reponse(p, instant, reservationActuelle, null);
    }

    public static PartieResponse reponse(Partie p, LocalDateTime instant, boolean reservationActuelle, DecisionPartie decision) {
        return reponse(p, instant, reservationActuelle, decision, false);
    }

    public static PartieResponse reponse(Partie p, LocalDateTime instant, boolean reservationActuelle,
                                         DecisionPartie decision, boolean payee) {
        Reservation r = p.getReservation();
        boolean active = p.getFinReelle() == null;
        boolean echue = active && !instant.isBefore(p.getFinPrevue());
        boolean imminente = active && !echue && !instant.isBefore(p.getFinPrevue().minusMinutes(5));
        Long duree = active ? null : Duration.between(p.getDebutReel(), p.getFinReelle()).toSeconds();
        return new PartieResponse(p.getId(), p.getPoste().getId(), p.getPoste().getNom(), p.getActivite(),
            r == null ? null : r.getId(), r == null ? null : r.getNomClient(),
            p.getNombreJoueurs(), p.getTarifHoraire(), p.getDebutReel(), p.getFinPrevue(), p.getFinReelle(),
            p.getStatut(), duree, instant, imminente, echue && instant.isAfter(p.getFinPrevue()),
            echue && reservationActuelle, decision == null ? "0" : decision.revision(), DecisionResponse.de(decision),
            p.getMontant(), active ? null : payee ? StatutPaiement.PAYE : StatutPaiement.EN_ATTENTE);
    }
}
