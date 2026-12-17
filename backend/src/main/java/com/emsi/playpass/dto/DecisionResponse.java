package com.emsi.playpass.dto;

import com.emsi.playpass.entity.DecisionPartie;
import com.emsi.playpass.enums.TypeDecision;
import java.time.LocalDateTime;

public record DecisionResponse(Long id, TypeDecision type, String source, String destination,
    Long destinationId, LocalDateTime decideLe, LocalDateTime finInitiale, Integer minutesDemandees,
    LocalDateTime debut, LocalDateTime fin, LocalDateTime traiteLe) {

    public static DecisionResponse de(DecisionPartie d) {
        if (d == null) return null;
        return new DecisionResponse(d.getId(), d.getType(), d.getSource().getNom(), d.getDestination().getNom(),
            d.getDestination().getId(), d.getDecideLe(), d.getFinInitiale(), d.getMinutesDemandees(),
            d.getDebut(), d.getFin(), d.getTraiteLe());
    }
}
