package com.emsi.playpass;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.*;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;

@SpringBootTest(properties={
    "spring.datasource.url=jdbc:h2:mem:postes;MODE=MariaDB",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create"
})
@AutoConfigureMockMvc
@Transactional
class PosteApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    static final String API = "/api/postes";

    String corps(String nom, String type, String tarif, String manettes) {
        return """
            {"nom":"%s","type":"%s","tarifHoraire":%s,"nombreManettes":%s}
            """.formatted(nom, type, tarif, manettes);
    }

    ResultActions ajouter(String nom, String type, String tarif, String manettes) throws Exception {
        return mvc.perform(post(API).contentType(APPLICATION_JSON).content(corps(nom,type,tarif,manettes)));
    }

    long creer(String nom, String type) throws Exception {
        var resultat = ajouter(nom,type,"30.20",type.equals("PS5") ? "2" : "null")
            .andExpect(status().isCreated()).andExpect(jsonPath("$.statut").value("LIBRE"))
            .andExpect(jsonPath("$.type").value(type)).andReturn();
        return json.readTree(resultat.getResponse().getContentAsString()).get("id").asLong();
    }

    @ParameterizedTest
    @ValueSource(strings={"BILLARD","BABY_FOOT","PS5"})
    void creation(String type) throws Exception {
        long id = creer("Salle",type);
        mvc.perform(get(API+"/"+id)).andExpect(jsonPath("$.nom").value("Salle"));
    }

    @ParameterizedTest
    @CsvSource({"'  ',BILLARD,1,null,nom", "A,BILLARD,-1,null,tarifHoraire",
        "A,BILLARD,0,null,tarifHoraire", "A,BILLARD,1.234,null,tarifHoraire",
        "A,PS5,1,null,nombreManettes", "A,PS5,1,-1,nombreManettes",
        "A,PS5,1,1.5,nombreManettes", "A,BABY_FOOT,1,1,nombreManettes",
        "A,AUTRE,1,null,type"})
    void refus(String nom,String type,String tarif,String manettes,String champ) throws Exception {
        ajouter(nom,type,tarif,manettes).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.champs."+champ).exists());
    }

    @Test void doublon() throws Exception {
        creer("Billard 01","BILLARD");
        ajouter("  billard   01 ","PS5","1","2").andExpect(status().isConflict());
    }

    @Test void modification() throws Exception {
        long id = creer("A","PS5");
        mvc.perform(put(API+"/"+id).contentType(APPLICATION_JSON).content(corps("B","BILLARD","10","2")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.nom").value("B"))
            .andExpect(jsonPath("$.nombreManettes").doesNotExist());
    }

    @Test void suppression() throws Exception {
        long id = creer("A","PS5");
        mvc.perform(delete(API+"/"+id)).andExpect(status().isNoContent());
        mvc.perform(get(API+"/"+id)).andExpect(status().isNotFound());
    }

    @Test void introuvable() throws Exception {
        mvc.perform(get(API+"/99999")).andExpect(status().isNotFound());
    }

    void etat(long id,String etat,String statut) throws Exception {
        mvc.perform(patch(API+"/"+id+"/etat").contentType(APPLICATION_JSON)
            .content("{\"etatTechnique\":\""+etat+"\"}")).andExpect(status().isOk())
            .andExpect(jsonPath("$.statut").value(statut));
    }

    @Test void changementEtat() throws Exception {
        long id = creer("A","PS5");
        etat(id,"HORS_SERVICE","HORS_SERVICE");
        etat(id,"EN_SERVICE","LIBRE");
    }

    @Test void filtres() throws Exception {
        creer("Alpha","BILLARD");
        creer("Alpha 2","PS5");
        etat(creer("Alpha 3","PS5"),"HORS_SERVICE","HORS_SERVICE");
        mvc.perform(get(API+"?type=PS5")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get(API+"?type=PS5&etatTechnique=EN_SERVICE&recherche=alp"))
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].nom").value("Alpha 2"));
    }

    @Test void statistiques() throws Exception {
        creer("B","BILLARD");
        creer("F","BABY_FOOT");
        etat(creer("P","PS5"),"HORS_SERVICE","HORS_SERVICE");
        mvc.perform(get(API+"/statistiques")).andExpect(content().json("""
            {"total":3,"libres":2,"horsService":1,"billards":1,"babyFoots":1,"ps5":1}
            """));
    }
}
