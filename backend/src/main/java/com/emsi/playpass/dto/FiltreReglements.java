package com.emsi.playpass.dto;

import com.emsi.playpass.enums.*;
import java.time.LocalDate;

public record FiltreReglements(LocalDate dateDebut, LocalDate dateFin, TypeActivite activite,
    Long posteId, ModePaiement modePaiement, String nomClient, String reference) {}
