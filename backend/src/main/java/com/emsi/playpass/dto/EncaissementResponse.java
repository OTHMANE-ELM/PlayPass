package com.emsi.playpass.dto;

import com.emsi.playpass.enums.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EncaissementResponse(Long partieId, Long posteId, String nomPoste, TypeActivite activite,
    String nomClient, int nombreJoueurs, LocalDateTime debutReel, LocalDateTime finReelle,
    Long dureeReelleSecondes, BigDecimal tarifHoraire, BigDecimal montant, StatutPaiement statutPaiement,
    Long reglementId, String reference, ModePaiement modePaiement, LocalDateTime datePaiement) {}
