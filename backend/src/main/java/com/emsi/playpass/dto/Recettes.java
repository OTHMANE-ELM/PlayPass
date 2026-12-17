package com.emsi.playpass.dto;

import com.emsi.playpass.enums.TypeActivite;
import java.math.BigDecimal;
import java.time.LocalDate;

public record Recettes(LocalDate date, BigDecimal totalEncaisse, BigDecimal resteAEncaisser,
    long partiesPayees, long partiesImpayees, long aVerifier, BigDecimal especes, BigDecimal carteBancaire) {
    public record Jour(LocalDate date, BigDecimal montant) {}
    public record Activite(TypeActivite activite, BigDecimal montant) {}
}
