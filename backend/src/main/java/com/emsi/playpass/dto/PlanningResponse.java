package com.emsi.playpass.dto;

import com.emsi.playpass.enums.*;
import java.time.*;
import java.util.List;

public record PlanningResponse(LocalDate date, LocalDateTime heureServeur, List<Ligne> postes) {
    public record Ligne(Long posteId, String nomPoste, TypeActivite typeActivite, EtatTechnique etatTechnique,
        LocalDateTime estimeeApres, boolean liberationInconnue, List<Evenement> evenements) {}

    public enum Type { RESERVATION, PARTIE, TRANSFERT }

    // debut et fin bornent le segment visible, les autres horaires décrivent la source.
    public record Evenement(Long id, Type type, Long partieId, Long reservationId,
        LocalDateTime debut, LocalDateTime fin, LocalDateTime debutInitial, LocalDateTime finPrevue,
        LocalDateTime finReelle, String nomClient, int nombreJoueurs, String statut,
        boolean finImminente, boolean conflit, String precision) {}
}
