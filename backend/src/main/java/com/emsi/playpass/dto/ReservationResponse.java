package com.emsi.playpass.dto;

import com.emsi.playpass.enums.*;
import java.time.LocalDateTime;

public record ReservationResponse(Long id, Long version, String nomClient, String telephoneClient,
    Long posteId, String nomPoste, TypeActivite typeActivite, LocalDateTime dateHeureDebut,
    LocalDateTime dateHeureFin, long dureeMinutes, int nombreJoueurs, StatutReservation statut,
    boolean passee, boolean partieDemarree, boolean demarrable, String commentaire, LocalDateTime dateCreation, LocalDateTime dateModification,
    LocalDateTime dateAnnulation) {}
