package com.emsi.playpass.service;

import com.emsi.playpass.exception.ErreurMetier;
import java.math.*;
import java.time.*;
import org.springframework.stereotype.Service;
import static org.springframework.http.HttpStatus.CONFLICT;

@Service
public class TarificationService {
    public BigDecimal calculer(BigDecimal tarif, LocalDateTime debut, LocalDateTime fin) {
        if (tarif == null || tarif.signum() <= 0 || debut == null || fin == null || fin.isBefore(debut))
            throw new ErreurMetier(CONFLICT, null, "Vérifiez le tarif et les horaires de cette partie.");
        long secondes = Duration.between(debut, fin).toSeconds();
        return tarif.multiply(BigDecimal.valueOf(secondes))
            .divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP);
    }
}
