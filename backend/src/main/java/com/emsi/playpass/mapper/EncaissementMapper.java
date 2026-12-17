package com.emsi.playpass.mapper;

import com.emsi.playpass.dto.EncaissementResponse;
import com.emsi.playpass.entity.*;
import com.emsi.playpass.enums.*;
import java.time.Duration;

public class EncaissementMapper {
    public static EncaissementResponse de(Partie p, Reglement r) {
        var client = p.getReservation();
        Long duree = p.getFinReelle() == null || p.getDebutReel() == null ? null
            : Duration.between(p.getDebutReel(),p.getFinReelle()).toSeconds();
        return new EncaissementResponse(p.getId(), p.getPoste().getId(), p.getPoste().getNom(), p.getActivite(),
            client == null ? null : client.getNomClient(), p.getNombreJoueurs(), p.getDebutReel(), p.getFinReelle(),
            duree, p.getTarifHoraire(), r == null ? p.getMontant() : r.getMontant(),
            p.getStatut() == StatutPartie.EN_COURS ? null : r == null ? StatutPaiement.EN_ATTENTE : StatutPaiement.PAYE,
            r == null ? null : r.getId(), r == null ? null : r.getReference(),
            r == null ? null : r.getModePaiement(), r == null ? null : r.getDatePaiement());
    }
}
