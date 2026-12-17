package com.emsi.playpass;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.exception.ErreurMetier;
import com.emsi.playpass.service.*;
import java.math.BigDecimal;
import java.time.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static com.emsi.playpass.enums.StatutReservation.*;
import static com.emsi.playpass.enums.TypeActivite.*;
import static com.emsi.playpass.enums.EtatTechnique.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:reservations;MODE=MariaDB",
    "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create"})
@AutoConfigureMockMvc
@Transactional
class SuggestionTest {
    @Autowired PosteService postes;
    @Autowired ReservationService reservations;
    @Autowired PartieService parties;
    @Autowired ProlongationService prolongations;
    @Autowired SuggestionService service;
    @Autowired MockMvc mvc;
    @MockitoBean Clock horloge;
    static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");
    final LocalDateTime maintenant = LocalDateTime.parse("2030-06-10T18:00");
    long premier;

    @BeforeEach void preparer() {
        when(horloge.getZone()).thenReturn(ZONE);
        when(horloge.instant()).thenReturn(maintenant.atZone(ZONE).toInstant());
        premier = creer("Billard 01", BILLARD);
    }

    long creer(String nom, TypeActivite type) {
        return postes.creer(new PosteRequest(nom,type,BigDecimal.TEN,EN_SERVICE,type == PS5 ? 2 : null,null)).id();
    }

    void reserver(long id, int decalage, int minutes) {
        reservations.creer(new ReservationRequest("Client",null,id,maintenant.plusMinutes(decalage),
            minutes,2,null,CONFIRMEE,null));
    }

    SuggestionResponse chercher() { return service.rechercher(BILLARD,2,60); }

    @Test void demonstration() throws Exception {
        long second = creer("Billard 02", BILLARD);
        long baby = creer("Baby-foot 01", BABY_FOOT);
        parties.demarrer(new PartieRequest(premier,15,2));
        parties.demarrer(new PartieRequest(second,30,2));
        reserver(premier,35,60);
        reserver(baby,20,90);
        mvc.perform(get("/api/suggestions?typeActivite=BILLARD&nombreJoueurs=2&dureeMinutes=60"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.horizonHeures").value(24))
            .andExpect(jsonPath("$.principale.nomPoste").value("Billard 02"))
            .andExpect(jsonPath("$.principale.dateHeureDebut").value("2030-06-10T18:30:00"))
            .andExpect(jsonPath("$.principale.dateHeureFin").value("2030-06-10T19:30:00"))
            .andExpect(jsonPath("$.principale.attenteMinutes").value(30))
            .andExpect(jsonPath("$.principale.estimee").value(true))
            .andExpect(jsonPath("$.alternative.nomPoste").value("Baby-foot 01"))
            .andExpect(jsonPath("$.alternative.dureeMinutes").value(20));
    }

    @Test void immediatEgaliteEtBorneExacte() {
        creer("Billard 02", BILLARD);
        creer("Baby", BABY_FOOT);
        reserver(premier,60,60);
        var r = chercher();
        assertEquals(premier,r.principale().posteId());
        assertEquals(0,r.principale().attenteMinutes());
        assertNull(r.alternative());
        parties.demarrer(new PartieRequest(premier,60,2));
    }

    @Test void incompatibles() {
        postes.modifier(premier,new PosteRequest("Billard 01",BILLARD,BigDecimal.TEN,HORS_SERVICE,null,null));
        creer("Console",PS5);
        assertNull(chercher().principale());
        assertNull(service.rechercher(PS5,3,20).principale());
    }

    @Test void horizonEtAbsenceAlternative() {
        creer("Baby",BABY_FOOT);
        reserver(premier,0,1381);
        assertNull(chercher().principale());
        assertNull(chercher().alternative());
        assertNotNull(service.rechercher(BILLARD,2,59).principale());
    }

    @Test void depassement() {
        parties.demarrer(new PartieRequest(premier,5,2));
        when(horloge.instant()).thenReturn(maintenant.plusMinutes(6).atZone(ZONE).toInstant());
        assertNull(chercher().principale());
    }

    @Test void transfertConfirme() {
        long second = creer("Billard 02", BILLARD);
        var p = parties.demarrer(new PartieRequest(premier,15,2));
        reserver(premier,15,120);
        var d = prolongations.decider(p.id(),new DecisionRequest(DecisionRequest.Choix.PROLONGER,"0",second,30,30));
        assertEquals(maintenant.plusMinutes(45),chercher().principale().dateHeureDebut());
        assertEquals(second,chercher().principale().posteId());
        assertNotNull(d.decision());
    }

    @Test void prolongationEtAttenteLimitee() {
        creer("Baby",BABY_FOOT);
        var p = parties.demarrer(new PartieRequest(premier,15,2));
        prolongations.decider(p.id(),new DecisionRequest(DecisionRequest.Choix.PROLONGER,"0",premier,30,30));
        assertEquals(45,chercher().principale().attenteMinutes());
        assertEquals(45,chercher().alternative().dureeMinutes());
    }

    @Test void conflitPuisRecalcul() {
        var choix = chercher().principale();
        reserver(premier,10,30);
        var erreur = assertThrows(ErreurMetier.class,
            () -> parties.demarrer(new PartieRequest(choix.posteId(),60,2)));
        assertEquals(409,erreur.code.value());
        assertEquals(40,chercher().principale().attenteMinutes());
    }

    @Test void attenteEtAnnulationNeBloquentPas() {
        var demande = new ReservationRequest("Client", null, premier, maintenant.plusMinutes(15),
            60, 2, null, EN_ATTENTE, null);
        var r = reservations.creer(demande);
        assertEquals(0, chercher().principale().attenteMinutes());
        var confirmation = reservations.confirmer(r.id(), r.version());
        assertEquals(75, chercher().principale().attenteMinutes());
        reservations.annuler(r.id(), confirmation.version());
        assertEquals(0, chercher().principale().attenteMinutes());
    }

    @Test void prioriteALaPlusLongueAlternativeCompatible() {
        long baby = creer("Baby-foot", BABY_FOOT);
        long console = creer("Console", PS5);
        reserver(premier, 0, 45);
        reserver(baby, 10, 10);
        assertEquals(console, chercher().alternative().posteId());
        assertEquals(baby, service.rechercher(BILLARD,3,60).alternative().posteId());
    }

    @Test void horairesPrecisEtConflitDeReservation() {
        parties.demarrer(new PartieRequest(premier, 30, 2));
        var choix = chercher().principale();
        assertNull(chercher().alternative());
        reserver(premier, 30, 60);
        var demande = new ReservationRequest("Client", null, premier, choix.dateHeureDebut(),
            60, 2, null, CONFIRMEE, null);
        var erreur = assertThrows(ErreurMetier.class, () -> reservations.creer(demande));
        assertEquals(409, erreur.code.value());
        assertEquals(90, chercher().principale().attenteMinutes());
    }

    @Test void saisieInvalide() throws Exception {
        mvc.perform(get("/api/suggestions?typeActivite=BILLARD&nombreJoueurs=2&dureeMinutes=0"))
            .andExpect(status().isBadRequest());
    }
}
