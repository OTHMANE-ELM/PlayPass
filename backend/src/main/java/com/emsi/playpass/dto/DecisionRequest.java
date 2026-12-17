package com.emsi.playpass.dto;

import jakarta.validation.constraints.*;

public record DecisionRequest(
    @NotNull(message="Choisissez une décision.") Choix choix,
    @NotBlank(message="Rechargez la partie pour obtenir sa révision.") String revision,
    Long posteId,
    @Positive(message="La durée demandée doit être positive.") Integer minutesDemandees,
    @Positive(message="La durée choisie doit être positive.") Integer minutes
) {
    public enum Choix { REPORTER, TERMINER, PROLONGER }
}
