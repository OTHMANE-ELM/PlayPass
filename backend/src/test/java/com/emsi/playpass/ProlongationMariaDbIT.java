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
import org.springframework.transaction.*;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@SpringBootTest(properties={
    "spring.datasource.url=jdbc:mariadb://localhost:3306/playpass_resa_test_261216",
    "spring.jpa.hibernate.ddl-auto=validate"
})
class ProlongationMariaDbIT {
    @Autowired ProlongationService service;
    @Autowired PosteService postes;
    @Autowired PartieService parties;
    @Autowired ReservationService reservations;
    @Autowired PlatformTransactionManager transactions;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean Clock horloge;

    @ParameterizedTest
    @ValueSource(booleans={false,true})
    void concurrence(boolean transfert) throws Exception {
        assertEquals("playpass_resa_test_261216",jdbc.queryForObject("select database()",String.class));
        ZoneId zone = ZoneId.of("Africa/Casablanca");
        LocalDateTime debut = LocalDateTime.of(2030,6,10,18,0);
        when(horloge.getZone()).thenReturn(zone);
        when(horloge.instant()).thenReturn(debut.atZone(zone).toInstant());
        long poste = postes.creer(new PosteRequest("Jeu "+UUID.randomUUID(),TypeActivite.BILLARD,
            BigDecimal.TEN,EtatTechnique.EN_SERVICE,null,null)).id();
        long cible = transfert ? postes.creer(new PosteRequest("Cible "+UUID.randomUUID(),TypeActivite.BILLARD,
            BigDecimal.TEN,EtatTechnique.EN_SERVICE,null,null)).id() : poste;
        long partie = parties.demarrer(new PartieRequest(poste,30,2)).id();
        if (transfert) reservations.creer(new ReservationRequest("Client",null,poste,
            debut.plusMinutes(45),30,2,null,StatutReservation.CONFIRMEE,null));
        when(horloge.instant()).thenReturn(debut.plusMinutes(25).atZone(zone).toInstant());
        var options = service.propositions(partie,30);
        assertTrue(options.options().stream().anyMatch(o -> o.posteId()==cible && o.minutes()==30));
        var demande = new DecisionRequest(DecisionRequest.Choix.PROLONGER,options.revision(),cible,30,30);
        var reservation = new ReservationRequest("Concurrent",null,cible,
            debut.plusMinutes(35),20,2,null,StatutReservation.CONFIRMEE,null);
        var tx = new TransactionTemplate(transactions);
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        var barriere = new CyclicBarrier(2);
        var connexions = ConcurrentHashMap.<Long>newKeySet();
        try (var pool = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> resultats = new ArrayList<>();
            for (int i=0; i<2; i++) {
                boolean reserver = i==1;
                resultats.add(pool.submit(() -> {
                    try {
                        return tx.execute(status -> {
                            connexions.add(jdbc.queryForObject("select connection_id()",Long.class));
                            try {
                                barriere.await(10,TimeUnit.SECONDS);
                            } catch (Exception e) {
                                throw new IllegalStateException(e);
                            }
                            if (reserver) reservations.creer(reservation);
                            else service.decider(partie,demande);
                            return 200;
                        });
                    } catch (ErreurMetier e) {
                        return e.code.value();
                    }
                }));
            }
            var codes = new ArrayList<Integer>();
            for (var resultat : resultats) codes.add(resultat.get(30,TimeUnit.SECONDS));
            assertEquals(2,connexions.size());
            assertEquals(List.of(200,409),codes.stream().sorted().toList());
            int extensions = jdbc.queryForObject(
                "select count(*) from decisions_partie where partie_id=? and destination_id=?",Integer.class,partie,cible);
            int confirmees = jdbc.queryForObject(
                "select count(*) from reservations where poste_id=? and statut='CONFIRMEE'",Integer.class,cible);
            assertEquals(1,extensions+confirmees);
            assertEquals(debut.plusMinutes(!transfert && extensions==1 ? 60 : 30),parties.lire(partie).finPrevue());
        }
    }
}
