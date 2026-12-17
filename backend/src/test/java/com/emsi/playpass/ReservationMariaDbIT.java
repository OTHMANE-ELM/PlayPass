package com.emsi.playpass;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.exception.ErreurMetier;
import com.emsi.playpass.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static com.emsi.playpass.enums.StatutReservation.*;

// Exécution explicite sur une base de test préparée avec les deux scripts de schéma.
@SpringBootTest(properties={
    "spring.datasource.url=jdbc:mariadb://localhost:3306/playpass_resa_test_261216",
    "spring.jpa.hibernate.ddl-auto=validate"
})
class ReservationMariaDbIT {
    @Autowired PosteService postes;
    @Autowired ReservationService reservations;
    @Autowired PlatformTransactionManager transactions;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean Clock horloge;

    @ParameterizedTest
    @ValueSource(booleans={true,false})
    void deuxTransactionsUnSeulCreneau(boolean enAttente) throws Exception {
        assertEquals("playpass_resa_test_261216", jdbc.queryForObject("select database()",String.class));
        when(horloge.getZone()).thenReturn(ZoneId.of("Africa/Casablanca"));
        when(horloge.instant()).thenReturn(Instant.parse("2030-01-01T10:00:00Z"));
        long poste = postes.creer(new PosteRequest("Test "+UUID.randomUUID(), TypeActivite.BILLARD,
            BigDecimal.TEN, EtatTechnique.EN_SERVICE, null, null)).id();
        var demande = new ReservationRequest("Test", null, poste, LocalDateTime.of(2030,1,2,18,0),
            60, 2, null, enAttente ? EN_ATTENTE : CONFIRMEE, null);
        var barriere = new CyclicBarrier(2);
        var connexions = ConcurrentHashMap.<Long>newKeySet();
        var tx = new TransactionTemplate(transactions);
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        try (var pool = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> resultats = new ArrayList<>();
            for (int i=0; i<2; i++) {
                Long id = enAttente ? reservations.creer(demande).id() : null;
                resultats.add(pool.submit(() -> {
                    try {
                        return tx.execute(status -> {
                            connexions.add(jdbc.queryForObject("select connection_id()", Long.class));
                            try {
                                barriere.await(10,TimeUnit.SECONDS);
                            } catch (Exception e) {
                                throw new IllegalStateException(e);
                            }
                            if (enAttente) reservations.confirmer(id, null);
                            else reservations.creer(demande);
                            return 200;
                        });
                    } catch (ErreurMetier e) {
                        return e.code.value();
                    }
                }));
            }
            List<Integer> codes = new ArrayList<>();
            for (var resultat : resultats) codes.add(resultat.get(30,TimeUnit.SECONDS));
            assertEquals(2, connexions.size());
            assertEquals(List.of(200,409), codes.stream().sorted().toList());
            assertEquals(1, jdbc.queryForObject(
                "select count(*) from reservations where poste_id=? and statut='CONFIRMEE'",Integer.class,poste));
        }
    }
}
