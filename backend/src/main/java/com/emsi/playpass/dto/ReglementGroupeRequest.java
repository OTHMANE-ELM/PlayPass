package com.emsi.playpass.dto;

import com.emsi.playpass.enums.ModePaiement;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public record ReglementGroupeRequest(
    @NotEmpty(message="Sélectionnez au moins une partie.") List<@NotNull @Positive Long> partieIds,
    @NotNull(message="Choisissez le mode de paiement.") ModePaiement modePaiement,
    @NotNull(message="Indiquez le total affiché.") @PositiveOrZero BigDecimal totalAttendu) {}
