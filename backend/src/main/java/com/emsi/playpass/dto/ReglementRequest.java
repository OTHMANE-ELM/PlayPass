package com.emsi.playpass.dto;

import com.emsi.playpass.enums.ModePaiement;
import jakarta.validation.constraints.*;

public record ReglementRequest(
    @NotNull(message="Indiquez la partie.") @Positive(message="Identifiant de partie invalide.") Long partieId,
    @NotNull(message="Choisissez le mode de paiement.") ModePaiement modePaiement) {}
