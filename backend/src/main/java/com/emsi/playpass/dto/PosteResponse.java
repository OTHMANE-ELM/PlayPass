package com.emsi.playpass.dto;

import com.emsi.playpass.enums.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PosteResponse(Long id, String nom, TypeActivite type, BigDecimal tarifHoraire,
    EtatTechnique etatTechnique, Integer nombreManettes, String description,
    LocalDateTime dateCreation, LocalDateTime dateModification, Statut statut) {}
