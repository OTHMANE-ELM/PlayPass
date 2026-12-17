package com.emsi.playpass;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.emsi.playpass.dto.PosteRequest;
import com.emsi.playpass.service.PosteService;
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
import static com.emsi.playpass.enums.EtatTechnique.*;
import static com.emsi.playpass.enums.TypeActivite.*;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={
    "spring.datasource.url=jdbc:h2:mem:reservations;MODE=MariaDB",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create"
})
@AutoConfigureMockMvc
@Transactional
class ReservationApiTest {
    static final String API = "/api/reservations";
    static final String JOUR = "2030-06-10";
    static final ZoneId MAROC = ZoneId.of("Africa/Casablanca");
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired PosteService postes;
    @MockitoBean Clock horloge;
    long billard, ps5, panne;

    void heure(String heure) {
        when(horloge.instant()).thenReturn(LocalDateTime.parse(JOUR+"T"+heure).atZone(MAROC).toInstant());
    }

    @BeforeEach void preparer() {
        when(horloge.getZone()).thenReturn(MAROC);
        heure("16:00");
        billard = postes.creer(new PosteRequest("Billard", BILLARD, BigDecimal.TEN, EN_SERVICE, null, null)).id();
        ps5 = postes.creer(new PosteRequest("PS5", PS5, BigDecimal.TEN, EN_SERVICE, 2, null)).id();
        panne = postes.creer(new PosteRequest("Panne", BABY_FOOT, BigDecimal.TEN, HORS_SERVICE, null, null)).id();
    }

    ObjectNode demande() {
        return json.createObjectNode().put("nomClient","Amine").put("posteId",billard)
            .put("dateHeureDebut",JOUR+"T18:00").put("dureeMinutes",60)
            .put("telephoneClient","06 12 34 56 78").put("nombreJoueurs",2).put("statut","CONFIRMEE");
    }

    ResultActions poster(ObjectNode d) throws Exception {
        return mvc.perform(post(API).contentType(APPLICATION_JSON).content(d.toString()));
    }

    long creer(ObjectNode d) throws Exception {
        var reponse = poster(d).andExpect(status().isCreated()).andReturn().getResponse();
        return json.readTree(reponse.getContentAsString()).get("id").asLong();
    }

    ResultActions modifier(long id, ObjectNode d) throws Exception {
        return mvc.perform(put(API+"/"+id).contentType(APPLICATION_JSON).content(d.toString()));
    }

    ResultActions action(long id, String route) throws Exception {
        return mvc.perform(patch(API+"/"+id+"/"+route));
    }

    @Test void creation() throws Exception {
        poster(demande().put("dureeMinutes",37)).andExpect(status().isCreated())
            .andExpect(jsonPath("$.dateHeureFin").value(JOUR+"T18:37:00"))
            .andExpect(jsonPath("$.telephoneClient").value("0612345678"));
    }

    @Test void attente() throws Exception {
        var d = demande();
        d.remove("statut");
        poster(d).andExpect(jsonPath("$.statut").value("EN_ATTENTE"));
        creer(demande());
    }

    @Test void confirmerUneSeuleFois() throws Exception {
        long id = creer(demande().put("statut","EN_ATTENTE"));
        action(id,"confirmer").andExpect(jsonPath("$.statut").value("CONFIRMEE"));
        action(id,"confirmer").andExpect(status().isOk());
        mvc.perform(get(API)).andExpect(jsonPath("$.length()").value(1));
    }

    @Test void annulerEtLiberer() throws Exception {
        long id = creer(demande());
        action(id,"annuler").andExpect(jsonPath("$.dateAnnulation").exists())
            .andExpect(jsonPath("$.statut").value("ANNULEE"));
        creer(demande());
    }

    @Test void modificationSansAutoConflit() throws Exception {
        modifier(creer(demande()),demande().put("nomClient","Sara"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.nomClient").value("Sara"));
    }

    @Test void changerPoste() throws Exception {
        modifier(creer(demande()),demande().put("posteId",ps5)).andExpect(jsonPath("$.posteId").value(ps5));
        creer(demande());
    }

    @ParameterizedTest
    @CsvSource({"nomClient,'  '","telephoneClient,abc","dateHeureDebut,2030-06-09T18:00","statut,ANNULEE",
        "dureeMinutes,0","dureeMinutes,-1","nombreJoueurs,0","nombreJoueurs,-2"})
    void invalides(String champ, String valeur) throws Exception {
        poster(demande().put(champ,valeur)).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings={"posteId","dateHeureDebut","nomClient","nombreJoueurs","dureeMinutes"})
    void obligatoires(String champ) throws Exception {
        poster(demande().putNull(champ)).andExpect(status().isBadRequest());
    }

    @Test void dureeNonEntiere() throws Exception {
        poster(demande().put("dureeMinutes",1.5)).andExpect(status().isBadRequest());
    }

    @Test void posteAbsent() throws Exception {
        poster(demande().put("posteId",-1)).andExpect(status().isNotFound());
    }

    @Test void horsService() throws Exception {
        poster(demande().put("posteId",panne)).andExpect(status().isConflict());
    }

    @Test void tropDeJoueurs() throws Exception {
        poster(demande().put("posteId",ps5).put("nombreJoueurs",3)).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.champs.nombreJoueurs").exists());
    }

    @Test void postesDistinctsEtCapaciteExacte() throws Exception {
        creer(demande());
        creer(demande().put("posteId",ps5));
    }

    @ParameterizedTest
    @CsvSource({"17:00,60,201","17:30,60,409","18:00,60,409","18:15,30,409","18:30,60,409",
                "17:00,180,409","19:00,60,201"})
    void intervalles(String heure, int duree, int resultat) throws Exception {
        creer(demande());
        poster(demande().put("dateHeureDebut", JOUR+"T"+heure).put("dureeMinutes",duree))
            .andExpect(status().is(resultat));
    }

    @Test void conflitConserveOriginale() throws Exception {
        creer(demande());
        long id = creer(demande().put("dateHeureDebut",JOUR+"T20:00"));
        modifier(id,demande()).andExpect(status().isConflict());
        mvc.perform(get(API+"/"+id)).andExpect(jsonPath("$.dateHeureDebut").value(JOUR+"T20:00:00"));
    }

    @Test void confirmationEnConflit() throws Exception {
        long id = creer(demande().put("statut","EN_ATTENTE"));
        creer(demande());
        action(id,"confirmer").andExpect(status().isConflict());
        poster(demande().put("statut","EN_ATTENTE")).andExpect(status().isConflict());
        modifier(id,demande().put("statut","EN_ATTENTE")).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(strings={"nomClient=amin","telephoneClient=0612","typeActivite=BILLARD","statut=CONFIRMEE","date=2030-06-10"})
    void filtres(String filtre) throws Exception {
        creer(demande());
        creer(demande().put("nomClient","Sara").put("telephoneClient","+212712345678").put("posteId",ps5)
            .put("statut","EN_ATTENTE").put("dateHeureDebut","2030-06-11T09:00"));
        mvc.perform(get(API+"?"+filtre)).andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].nomClient").value("Amine"));
    }

    @Test void minuitEtStatistiques() throws Exception {
        creer(demande().put("dateHeureDebut",JOUR+"T23:30"));
        mvc.perform(get(API+"?date=2030-06-11")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(API+"/statistiques?date=2030-06-11")).andExpect(jsonPath("$.confirmees").value(1));
    }

    @ParameterizedTest
    @CsvSource({"17:59,LIBRE,0","18:00,RESERVE,1","18:59,RESERVE,1","19:00,LIBRE,0"})
    void statutDynamique(String h,String statut,int reserves) throws Exception {
        creer(demande());
        heure(h);
        mvc.perform(get("/api/postes/"+billard)).andExpect(jsonPath("$.statut").value(statut));
        mvc.perform(get("/api/postes/statistiques")).andExpect(jsonPath("$.reserves").value(reserves));
    }

    @Test void annuleeLectureSeule() throws Exception {
        long id = creer(demande());
        action(id,"annuler");
        modifier(id,demande()).andExpect(status().isConflict());
        action(id,"confirmer").andExpect(status().isConflict());
        mvc.perform(delete("/api/postes/"+billard)).andExpect(status().isConflict());
    }

    @Test void passeeLectureSeule() throws Exception {
        long id = creer(demande());
        heure("19:00");
        action(id,"annuler").andExpect(status().isConflict());
        mvc.perform(get(API+"/"+id)).andExpect(jsonPath("$.passee").value(true));
    }

    @Test void protectionPoste() throws Exception {
        creer(demande().put("posteId",ps5));
        mvc.perform(patch("/api/postes/"+ps5+"/etat").contentType(APPLICATION_JSON)
            .content("{\"etatTechnique\":\"HORS_SERVICE\"}")).andExpect(status().isConflict());
        for (String champs : new String[]{"\"type\":\"BILLARD\"","\"type\":\"PS5\",\"nombreManettes\":1"})
            mvc.perform(put("/api/postes/"+ps5).contentType(APPLICATION_JSON)
                .content("{\"nom\":\"PS5\",\"tarifHoraire\":10,"+champs+"}")).andExpect(status().isConflict());
    }

    @Test void versionEtStatut() throws Exception {
        long id = creer(demande());
        modifier(id,demande().put("statut","EN_ATTENTE")).andExpect(status().isBadRequest());
        modifier(id,demande().put("version",99)).andExpect(status().isConflict());
    }
}
