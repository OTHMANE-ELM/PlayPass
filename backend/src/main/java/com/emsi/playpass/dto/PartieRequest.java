package com.emsi.playpass.dto;

import jakarta.validation.constraints.*;

public record PartieRequest(
    @NotNull(message="Sélectionnez un poste.") Long posteId,
    @NotNull(message="Indiquez la durée.") @Positive(message="La durée doit être positive.") Integer dureeMinutes,
    @NotNull(message="Indiquez le nombre de joueurs.") @Positive(message="Il faut au moins un joueur.") Integer nombreJoueurs
) {}
