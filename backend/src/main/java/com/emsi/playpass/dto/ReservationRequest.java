package com.emsi.playpass.dto;

import com.emsi.playpass.enums.StatutReservation;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public record ReservationRequest(
    @NotBlank(message="Le nom du client est obligatoire.")
    @Size(max=120, message="Le nom est limité à 120 caractères.") String nomClient,
    @Pattern(regexp="(?:0[5-7]\\d{8}|\\+[1-9]\\d{7,14})", message="Numéro invalide. Exemple : 0612345678 ou +212612345678.")
    String telephoneClient,
    @NotNull(message="Sélectionnez un poste.") Long posteId,
    @NotNull(message="Indiquez la date et l’heure de début.") LocalDateTime dateHeureDebut,
    @NotNull(message="Indiquez une durée.") @Positive(message="La durée doit être positive.") Integer dureeMinutes,
    @NotNull(message="Indiquez le nombre de joueurs.") @Positive(message="Il faut au moins un joueur.") Integer nombreJoueurs,
    @Size(max=1000, message="Le commentaire est limité à 1 000 caractères.") String commentaire,
    StatutReservation statut, Long version
) {
    public ReservationRequest {
        if (nomClient != null) nomClient = nomClient.replaceAll("(?U)\\s+", " ").trim();
        if (telephoneClient != null) {
            telephoneClient = telephoneClient.replaceAll("[\\s().-]", "");
            if (telephoneClient.isEmpty()) telephoneClient = null;
        }
    }
}
