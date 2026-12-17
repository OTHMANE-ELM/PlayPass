package com.emsi.playpass.dto;

import java.time.LocalDateTime;
import java.util.List;

public record PropositionsResponse(String revision, int minutesDemandees, int minutesSurPlace,
    String motif, List<Option> options) {
    public record Option(Long posteId, String nomPoste, boolean surPlace, LocalDateTime debut,
                         LocalDateTime fin, int minutes) {}
}
