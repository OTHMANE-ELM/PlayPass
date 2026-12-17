package com.emsi.playpass.dto;

import com.emsi.playpass.enums.TypeActivite;
import java.time.LocalDateTime;

public record SuggestionResponse(LocalDateTime heureServeur, int horizonHeures,
                                 Option principale, Option alternative) {
    public record Option(Long posteId, String nomPoste, TypeActivite typeActivite,
                         LocalDateTime dateHeureDebut, LocalDateTime dateHeureFin,
                         int dureeMinutes, long attenteMinutes, boolean estimee) {}
}
