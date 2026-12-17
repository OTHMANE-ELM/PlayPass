package com.emsi.playpass.dto;

import com.emsi.playpass.enums.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record PosteRequest(
    @NotBlank(message="Le nom du poste est obligatoire.")
    @Size(max=100, message="Le nom est limité à 100 caractères.") String nom,
    @NotNull(message="Le type d’activité est obligatoire.") TypeActivite type,
    @NotNull(message="Le tarif horaire est obligatoire.")
    @Positive(message="Le tarif horaire doit être supérieur à zéro.")
    @Digits(integer=8, fraction=2, message="Le tarif accepte huit chiffres et deux décimales au maximum.") BigDecimal tarifHoraire,
    EtatTechnique etatTechnique,
    Integer nombreManettes,
    @Size(max=1000, message="La description est limitée à 1 000 caractères.") String description
) {
    public PosteRequest {
        if (nom != null) nom = nom.replaceAll("(?U)\\s+", " ").trim();
    }
}
