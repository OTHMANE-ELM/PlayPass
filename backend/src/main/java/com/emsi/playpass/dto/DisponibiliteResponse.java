package com.emsi.playpass.dto;

public record DisponibiliteResponse(Long posteId, String nomPoste, Integer nombreManettes,
    boolean disponible, String motif) {}
