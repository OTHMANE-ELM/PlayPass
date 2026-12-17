package com.emsi.playpass.dto;

import com.emsi.playpass.enums.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;

public record PartieResponse(Long id, Long posteId, String nomPoste, TypeActivite activite,
    Long reservationId, String nomClient, int nombreJoueurs, BigDecimal tarifHoraire,
    LocalDateTime debutReel, LocalDateTime finPrevue, LocalDateTime finReelle,
    StatutPartie statut, Long dureeReelleSecondes, LocalDateTime heureServeur,
    boolean finImminente, boolean depassement, boolean conflitReservation,
    String revision, DecisionResponse decision,
    BigDecimal montant, StatutPaiement statutPaiement) {}
