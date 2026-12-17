package com.emsi.playpass;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.service.*;
import com.fasterxml.jackson.databind.*;
import java.math.BigDecimal;
import java.time.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.*;
import org.springframework.transaction.annotation.Transactional;
import static com.emsi.playpass.enums.StatutReservation.*;
import static com.emsi.playpass.enums.TypeActivite.*;
import static com.emsi.playpass.enums.EtatTechnique.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:reservations;MODE=MariaDB",
    "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create"})
@AutoConfigureMockMvc
@Transactional
class PartieApiTest {
    static final String API = "/api/parties";
    static final String JOUR = "2030-06-10T";
    static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");
    @MockitoBean Clock horloge;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired PosteService postes;
    @Autowired ReservationService reservations;
    long billard, console, panne;

    void heure(String hhmm) {
        when(horloge.instant()).thenReturn(LocalDateTime.parse(JOUR+hhmm).atZone(ZONE).toInstant());
    }

    @BeforeEach void preparer() {
        when(horloge.getZone()).thenReturn(ZONE);
        heure("17:00");
        billard = postes.creer(new PosteRequest("Billard 02",BILLARD,new BigDecimal("40.00"),EN_SERVICE,null,null)).id();
        console = postes.creer(new PosteRequest("PS5",PS5,BigDecimal.TEN,EN_SERVICE,2,null)).id();
        panne = postes.creer(new PosteRequest("Panne",BABY_FOOT,BigDecimal.TEN,HORS_SERVICE,null,null)).id();
    }

    ReservationRequest demande(String debut, StatutReservation statut) {
        return new ReservationRequest("Amine",null,billard,LocalDateTime.parse(JOUR+debut),30,2,null,statut,null);
    }

    long reserver(String debut) {
        return reservations.creer(demande(debut,CONFIRMEE)).id();
    }

    ResultActions depuis(long id) throws Exception {
        return mvc.perform(post(API+"/reservation/"+id));
    }

    ResultActions direct(long poste,int duree,int joueurs) throws Exception {
        return mvc.perform(post(API).contentType(APPLICATION_JSON)
            .content(json.writeValueAsBytes(new PartieRequest(poste,duree,joueurs))));
    }

    JsonNode resultat(ResultActions a) throws Exception {
        return json.readTree(a.andReturn().getResponse().getContentAsByteArray());
    }

    long id(ResultActions a) throws Exception {
        return resultat(a.andExpect(status().isCreated())).get("id").asLong();
    }

    ResultActions lire(long id) throws Exception {
        return mvc.perform(get(API+"/"+id)).andExpect(status().isOk());
    }

    ResultActions cloturer(long id) throws Exception {
        return mvc.perform(patch(API+"/"+id+"/cloturer")).andExpect(status().isOk());
    }

    void etat(String valeur) throws Exception {
        mvc.perform(get("/api/postes/"+billard)).andExpect(jsonPath("$.statut").value(valeur));
    }

    @Test void demonstrationBillard02() throws Exception {
        long reservation = reserver("18:00");
        heure("18:05");
        long partie = id(depuis(reservation).andExpect(jsonPath("$.nomPoste").value("Billard 02"))
            .andExpect(jsonPath("$.debutReel").value(JOUR+"18:05:00"))
            .andExpect(jsonPath("$.finPrevue").value(JOUR+"18:30:00"))
            .andExpect(jsonPath("$.nombreJoueurs").value(2)));
        heure("18:24:59");
        lire(partie).andExpect(jsonPath("$.finImminente").value(false));
        heure("18:25");
        lire(partie).andExpect(jsonPath("$.finImminente").value(true));
        heure("18:30");
        etat("OCCUPE");
        lire(partie).andExpect(jsonPath("$.statut").value("EN_COURS"))
            .andExpect(jsonPath("$.finImminente").value(false));
        heure("18:32");
        lire(partie).andExpect(jsonPath("$.depassement").value(true));
        etat("OCCUPE");
        direct(billard,15,2).andExpect(status().isConflict());
        heure("18:35");
        cloturer(partie).andExpect(jsonPath("$.dureeReelleSecondes").value(1800))
            .andExpect(jsonPath("$.statut").value("TERMINEE"));
        heure("18:40");
        cloturer(partie).andExpect(jsonPath("$.finReelle").value(JOUR+"18:35:00"))
            .andExpect(jsonPath("$.dureeReelleSecondes").value(1800));
        etat("LIBRE");
    }

    @ParameterizedTest @ValueSource(strings={"17:59","18:30","19:00"})
    void horsCreneau(String debut) throws Exception {
        long reservation = reserver("18:00");
        heure(debut);
        depuis(reservation).andExpect(status().isConflict());
    }

    @ParameterizedTest @ValueSource(booleans={true,false})
    void enAttenteOuAnnulee(boolean annuler) throws Exception {
        long reservation = reservations.creer(demande("18:00",EN_ATTENTE)).id();
        if (annuler) reservations.annuler(reservation,null);
        heure("18:05");
        depuis(reservation).andExpect(status().isConflict());
    }

    @Test void clotureAnticipee() throws Exception {
        long reservation = reserver("18:00");
        heure("18:00");
        long partie = id(depuis(reservation));
        etat("OCCUPE");
        mvc.perform(get("/api/postes/statistiques")).andExpect(jsonPath("$.occupes").value(1))
            .andExpect(jsonPath("$.reserves").value(0));
        heure("18:12:03");
        cloturer(partie).andExpect(jsonPath("$.dureeReelleSecondes").value(723));
        etat("RESERVE");
        depuis(reservation).andExpect(status().isConflict());
        direct(billard,5,2).andExpect(status().isConflict());
        mvc.perform(patch("/api/reservations/"+reservation+"/annuler")).andExpect(status().isConflict());
        mvc.perform(put("/api/reservations/"+reservation).contentType(APPLICATION_JSON)
            .content(json.writeValueAsBytes(demande("19:00",CONFIRMEE)))).andExpect(status().isConflict());
        mvc.perform(get("/api/reservations/"+reservation)).andExpect(jsonPath("$.partieDemarree").value(true))
            .andExpect(jsonPath("$.demarrable").value(false));
    }

    @Test void conflitSuivant() throws Exception {
        long suivante = reserver("17:20");
        long partie = id(direct(billard,20,2));
        heure("17:22");
        lire(partie).andExpect(jsonPath("$.conflitReservation").value(true));
        depuis(suivante).andExpect(status().isConflict());
        assertEquals(CONFIRMEE,reservations.lire(suivante).statut());
        cloturer(partie);
        etat("RESERVE");
        id(depuis(suivante));
    }

    @ParameterizedTest @CsvSource({"19,201","20,201","21,409","30,409"})
    void frontiere(int minutes,int code) throws Exception {
        reserver("17:20");
        direct(billard,minutes,2).andExpect(status().is(code));
    }

    @Test void controles() throws Exception {
        direct(panne,30,1).andExpect(status().isConflict());
        direct(console,30,3).andExpect(status().isConflict());
        direct(console,30,2).andExpect(status().isCreated());
        direct(billard,0,2).andExpect(status().isBadRequest());
        direct(billard,1,0).andExpect(status().isBadRequest());
        direct(-1,1,1).andExpect(status().isNotFound());
    }

    @Test void disponibilitesEtDepassement() throws Exception {
        long partie = id(direct(billard,30,2));
        String url = "/api/reservations/disponibilites?typeActivite=BILLARD&dureeMinutes=15&nombreJoueurs=2&dateHeureDebut="+JOUR;
        mvc.perform(get(url+"17:29")).andExpect(jsonPath("$[0].disponible").value(false));
        mvc.perform(get(url+"17:30")).andExpect(jsonPath("$[0].disponible").value(true));
        mvc.perform(post("/api/reservations").contentType(APPLICATION_JSON)
            .content(json.writeValueAsBytes(demande("17:10",EN_ATTENTE)))).andExpect(status().isConflict());
        reserver("17:30");
        heure("17:31");
        mvc.perform(get(url+"20:00")).andExpect(jsonPath("$[0].disponible").value(false));
        mvc.perform(post("/api/reservations").contentType(APPLICATION_JSON)
            .content(json.writeValueAsBytes(demande("20:00",CONFIRMEE)))).andExpect(status().isConflict());
        cloturer(partie);
        mvc.perform(get(url+"20:00")).andExpect(jsonPath("$[0].disponible").value(true));
    }

    @Test void protectionPosteEtHistorique() throws Exception {
        long partie = id(direct(console,30,2));
        String url = "/api/postes/"+console;
        mvc.perform(patch(url+"/etat").contentType(APPLICATION_JSON)
            .content("{\"etatTechnique\":\"HORS_SERVICE\"}")).andExpect(status().isConflict());
        for (var d: new PosteRequest[]{
            new PosteRequest("PS5",PS5,BigDecimal.TEN,EN_SERVICE,1,null),
            new PosteRequest("Billard",BILLARD,BigDecimal.TEN,EN_SERVICE,null,null)})
            mvc.perform(put(url).contentType(APPLICATION_JSON).content(json.writeValueAsBytes(d)))
                .andExpect(status().isConflict());
        mvc.perform(delete(url)).andExpect(status().isConflict());
        postes.modifier(console,new PosteRequest("PS5",PS5,new BigDecimal("50.00"),EN_SERVICE,2,null));
        lire(partie).andExpect(jsonPath("$.tarifHoraire").value(10));
        heure("17:12");
        cloturer(partie);
        mvc.perform(delete(url)).andExpect(status().isConflict());
        mvc.perform(get(API+"?statut=TERMINEE")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(API+"?statut=EN_COURS")).andExpect(jsonPath("$.length()").value(0));
    }
}
