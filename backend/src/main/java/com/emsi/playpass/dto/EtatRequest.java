package com.emsi.playpass.dto;

import com.emsi.playpass.enums.EtatTechnique;
import jakarta.validation.constraints.NotNull;

public record EtatRequest(@NotNull(message="L’état technique est obligatoire.") EtatTechnique etatTechnique) {}
