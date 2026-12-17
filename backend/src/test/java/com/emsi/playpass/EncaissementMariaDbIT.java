package com.emsi.playpass;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.exception.ErreurMetier;
import com.emsi.playpass.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.*;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

class EncaissementMariaDbIT {
    private ConfigurableApplicationContext demarrer() {
        return new SpringApplicationBuilder(PlayPassApplication.class).web(WebApplicationType.NONE)
            .run("--spring.datasource.url=jdbc:mariadb://localhost:3306/playpass_resa_test_261216",
                 "--spring.jpa.hibernate.ddl-auto=validate");
    }

    @Test void concurrenceEtRedemarrage() throws Exception {
        EncaissementResponse recu;
        try (var app = demarrer()) {
            var jdbc = app.getBean(JdbcTemplate.class);
            assertEquals("playpass_resa_test_261216",jdbc.queryForObject("select database()",String.class));
            var caisse = app.getBean(EncaissementService.class);
            var recettes = app.getBean(RecettesService.class);
            var poste = app.getBean(PosteService.class).creer(new PosteRequest("Test "+UUID.randomUUID(),
                TypeActivite.BILLARD,new BigDecimal("40.00"),EtatTechnique.EN_SERVICE,null,null));
            // Ancienne partie complète, sans règlement. Aucun délai réel nécessaire.
            var fin = LocalDate.now(app.getBean(Clock.class)).minusDays(1).atTime(18,30);
            jdbc.update("""
                insert into parties(poste_id,activite,debut_reel,fin_prevue,fin_reelle,nombre_joueurs,
                                    tarif_horaire,statut,montant) values (?,'BILLARD',?,?,?,2,40,'TERMINEE',20)
                """,poste.id(),fin.minusMinutes(30),fin,fin);
            long id = jdbc.queryForObject("select id from parties where poste_id=?",Long.class,poste.id());
            var avant = recettes.statistiques(null);
            var tx = new TransactionTemplate(app.getBean(PlatformTransactionManager.class));
            tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
            var barriere = new CyclicBarrier(2);
            var connexions = ConcurrentHashMap.<Long>newKeySet();
            try (var pool = Executors.newFixedThreadPool(2)) {
                var resultats = new ArrayList<Future<Integer>>();
                for (var mode : ModePaiement.values()) resultats.add(pool.submit(() -> {
                    try {
                        return tx.execute(status -> {
                            connexions.add(jdbc.queryForObject("select connection_id()",Long.class));
                            try { barriere.await(10,TimeUnit.SECONDS); }
                            catch (Exception e) { throw new IllegalStateException(e); }
                            caisse.encaisser(new ReglementRequest(id,mode));
                            return 201;
                        });
                    } catch (ErreurMetier e) { return e.code.value(); }
                }));
                var codes = new ArrayList<Integer>();
                for (var resultat : resultats) codes.add(resultat.get(30,TimeUnit.SECONDS));
                assertEquals(2,connexions.size());
                assertEquals(List.of(201,409),codes.stream().sorted().toList());
            }
            assertEquals(1,jdbc.queryForObject("select count(*) from reglements where partie_id=?",Integer.class,id));
            var apres = recettes.statistiques(null);
            assertEquals(1,apres.partiesPayees()-avant.partiesPayees());
            assertEquals(20,apres.totalEncaisse().subtract(avant.totalEncaisse()).intValueExact());
            recu = caisse.detail(id);
        }
        try (var relance = demarrer()) {
            assertEquals(recu,relance.getBean(EncaissementService.class).detail(recu.partieId()));
        }
    }

    @Test void groupeAtomiqueEtPaiementConcurrent() throws Exception {
        try (var app = demarrer()) {
            var jdbc = app.getBean(JdbcTemplate.class);
            assertEquals("playpass_resa_test_261216",jdbc.queryForObject("select database()",String.class));
            var caisse = app.getBean(EncaissementService.class);
            var poste = app.getBean(PosteService.class).creer(new PosteRequest("Test "+UUID.randomUUID(),
                TypeActivite.BILLARD,new BigDecimal("40.00"),EtatTechnique.EN_SERVICE,null,null));
            var fin = LocalDateTime.now(app.getBean(Clock.class)).withNano(0);
            for (int i=0; i<2; i++) {
                jdbc.update("""
                    insert into parties(poste_id,activite,debut_reel,fin_prevue,fin_reelle,nombre_joueurs,
                                        tarif_horaire,statut,montant) values (?,'BILLARD',?,?,?,2,40,'TERMINEE',20)
                    """,poste.id(),fin.minusMinutes(30),fin,fin);
            }
            var ids = jdbc.queryForList("select id from parties where poste_id=? order by id desc",Long.class,poste.id());
            var demande = new ReglementGroupeRequest(ids,ModePaiement.ESPECES,new BigDecimal("40"));
            var tx = new TransactionTemplate(app.getBean(PlatformTransactionManager.class));
            tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
            assertThrows(IllegalStateException.class, () -> tx.executeWithoutResult(status -> {
                caisse.encaisserGroupe(demande);
                assertNotNull(caisse.detail(ids.getFirst()).reference());
                assertNotNull(caisse.detail(ids.getLast()).reference());
                throw new IllegalStateException("Erreur après insertion");
            }));
            for (long id : ids) assertNull(caisse.detail(id).reference());

            var depart = new CyclicBarrier(2);
            try (var pool = Executors.newFixedThreadPool(2)) {
                var groupe = pool.submit(() -> {
                    depart.await(10,TimeUnit.SECONDS);
                    try { caisse.encaisserGroupe(demande); return 201; }
                    catch (ErreurMetier e) { return e.code.value(); }
                });
                var individuel = pool.submit(() -> {
                    depart.await(10,TimeUnit.SECONDS);
                    try { caisse.encaisser(new ReglementRequest(ids.getFirst(),ModePaiement.CARTE_BANCAIRE)); return 201; }
                    catch (ErreurMetier e) { return e.code.value(); }
                });
                int code = groupe.get(30,TimeUnit.SECONDS);
                assertTrue(code==201 || code==409);
                assertEquals(code==201 ? 409 : 201,individuel.get(30,TimeUnit.SECONDS));
                assertNotNull(caisse.detail(ids.getFirst()).reference());
                assertEquals(code==201,caisse.detail(ids.getLast()).reference()!=null);
            }
        }
    }
}
