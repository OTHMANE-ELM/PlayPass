package com.emsi.playpass;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

class ReservationPersistanceIT {
    private ConfigurableApplicationContext demarrer() {
        return new SpringApplicationBuilder(PlayPassApplication.class)
            .web(WebApplicationType.NONE)
            .run("--spring.datasource.url=jdbc:mariadb://localhost:3306/playpass_resa_test_261216",
                 "--spring.jpa.hibernate.ddl-auto=validate");
    }

    @Test void relireApresRedemarrage() {
        ReservationResponse sauvegarde;
        try (var app = demarrer()) {
            assertEquals("playpass_resa_test_261216", app.getBean(JdbcTemplate.class)
                .queryForObject("select database()",String.class));
            var poste = app.getBean(PosteService.class).creer(new PosteRequest("Persistance "+UUID.randomUUID(),
                TypeActivite.BABY_FOOT, BigDecimal.TEN, EtatTechnique.EN_SERVICE, null, null));
            var debut = LocalDate.now(app.getBean(Clock.class)).plusDays(2).atTime(18,0);
            sauvegarde = app.getBean(ReservationService.class).creer(new ReservationRequest(
                "Test de persistance", null, poste.id(), debut, 45, 2, null, StatutReservation.CONFIRMEE, null));
        }
        // Le premier contexte et son pool JDBC sont fermés avant la seconde lecture.
        try (var app = demarrer()) {
            var relue = app.getBean(ReservationService.class).lire(sauvegarde.id());
            assertEquals(sauvegarde, relue);
        }
    }
}
