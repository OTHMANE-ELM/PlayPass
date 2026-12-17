package com.emsi.playpass;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.dto.DecisionRequest.Choix;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.exception.ErreurMetier;
import com.emsi.playpass.service.*;
import java.math.BigDecimal;
import java.time.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static com.emsi.playpass.enums.StatutReservation.*;
import static com.emsi.playpass.enums.TypeActivite.*;
import static com.emsi.playpass.enums.EtatTechnique.*;
import static com.emsi.playpass.enums.Statut.*;
import static com.emsi.playpass.enums.TypeDecision.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:reservations;MODE=MariaDB",
    "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create"})
@AutoConfigureMockMvc
@Transactional
class ProlongationTest {
    @Autowired PosteService postes;
    @Autowired ReservationService reservations;
    @Autowired PartieService parties;
    @Autowired ProlongationService service;
    @Autowired DisponibiliteService salle;
    @Autowired MockMvc mvc;
    @MockitoBean Clock horloge;
    static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");
    long source, cible, id, origine;

    LocalDateTime a(String heure) { return LocalDateTime.parse("2030-06-10T"+heure); }
    void heure(String heure) { when(horloge.instant()).thenReturn(a(heure).atZone(ZONE).toInstant()); }

    long poste(String nom, TypeActivite type, Integer manettes) {
        return postes.creer(new PosteRequest(nom,type,BigDecimal.TEN,EN_SERVICE,manettes,null)).id();
    }

    long reserver(long poste, String debut, int minutes) {
        return reservations.creer(new ReservationRequest("Client",null,poste,a(debut),
            minutes,2,null,CONFIRMEE,null)).id();
    }

    @BeforeEach void preparer() {
        when(horloge.getZone()).thenReturn(ZONE);
        heure("17:00");
        cible = poste("Billard 01", BILLARD, null);
        source = poste("Billard 02", BILLARD, null);
        origine = reserver(source,"18:00",30);
        heure("18:00");
        id = parties.demarrerReservation(origine).id();
        heure("18:25");
    }

    DecisionRequest choix(long destination, int minutes) {
        return new DecisionRequest(Choix.PROLONGER,"0",destination,30,minutes);
    }

    void conflit(Runnable operation) {
        assertEquals(409,assertThrows(ErreurMetier.class,operation::run).code.value());
    }

    PartieResponse prevoir() {
        reserver(source,"18:45",30);
        return service.decider(id,choix(cible,30));
    }

    @Test void demonstrationSurPlace() {
        reserver(source,"18:45",30);
        var propositions = service.propositions(id,30);
        assertEquals(15,propositions.minutesSurPlace());
        assertEquals(2,propositions.options().size());
        assertEquals(a("18:30"),propositions.options().getLast().debut());
        assertEquals(a("19:00"),propositions.options().getLast().fin());
        assertEquals(cible, propositions.options().getLast().posteId());
        assertEquals(LIBRE,postes.lire(cible).statut());
        var resultat = service.decider(id,choix(source,15));
        assertEquals(a("18:45"),resultat.finPrevue());
        assertEquals(a("18:00"),resultat.debutReel());
        assertEquals(origine,resultat.reservationId());
        assertFalse(resultat.finImminente());
        conflit(()->service.decider(id,choix(source,15)));
    }

    @Test void demonstrationTransfert() {
        postes.modifier(cible,new PosteRequest("Billard 01",BILLARD,new BigDecimal("65"),EN_SERVICE,null,null));
        var attente = prevoir();
        long transfert = attente.decision().id();
        assertEquals(TRANSFERT_PREVU,attente.decision().type());
        assertEquals(source,attente.posteId());
        assertEquals(OCCUPE,postes.lire(source).statut());
        assertEquals(LIBRE,postes.lire(cible).statut());
        assertFalse(salle.rechercher(BILLARD,a("18:45"),5,2,null).getFirst().disponible());
        conflit(()->reserver(cible,"18:50",15));
        conflit(()->parties.demarrer(new PartieRequest(cible,10,2)));
        conflit(()->postes.changerEtat(cible,EtatTechnique.HORS_SERVICE));
        conflit(()->service.traiter(id,transfert,true));
        reserver(cible,"19:00",15);
        heure("18:30");
        assertEquals(RESERVE,postes.lire(cible).statut());
        var resultat = service.traiter(id,transfert,true);
        assertEquals(id,resultat.id());
        assertEquals(cible,resultat.posteId());
        assertEquals(a("19:00"),resultat.finPrevue());
        assertEquals(a("18:00"),resultat.debutReel());
        assertEquals(origine,resultat.reservationId());
        assertEquals(0,BigDecimal.TEN.compareTo(resultat.tarifHoraire()));
        assertEquals(LIBRE,postes.lire(source).statut());
        assertEquals(OCCUPE,postes.lire(cible).statut());
        conflit(()->service.traiter(id,transfert,true));
        heure("18:45");
        assertEquals(RESERVE,postes.lire(source).statut());
        assertEquals(2700L,parties.cloturer(id).dureeReelleSecondes());
        assertEquals(TRANSFERT_EFFECTUE,service.historique(id).getFirst().type());
    }

    @Test void prolongationCompleteEtBorneExacte() {
        reserver(source,"19:00",30);
        assertEquals(1,service.propositions(id,30).options().size());
        assertEquals(a("19:00"),service.decider(id,choix(source,30)).finPrevue());
        assertEquals(0,service.propositions(id,15).minutesSurPlace());
    }

    @Test void aucuneMinuteEtAucuneAlternative() {
        reserver(source,"18:30:59",15);
        postes.changerEtat(cible,EtatTechnique.HORS_SERVICE);
        poste("Autre",BABY_FOOT,null);
        var reponse = service.propositions(id,30);
        assertTrue(reponse.options().isEmpty());
        assertNotNull(reponse.motif());
        assertEquals(0,reponse.minutesSurPlace());
    }

    @Test void manettesInsuffisantes() {
        long console = poste("PS5 01",PS5,4);
        poste("PS5 02",PS5,2);
        var jeu = parties.demarrer(new PartieRequest(console,5,4));
        reserver(console,"18:30",30);
        assertTrue(service.propositions(jeu.id(),15).options().isEmpty());
    }

    @Test void depassementSurPlace() {
        heure("18:36");
        assertEquals(a("18:36"),service.propositions(id,30).options().getFirst().debut());
        var resultat = service.decider(id,choix(source,30));
        assertEquals(a("19:06"),resultat.finPrevue());
        assertEquals(a("18:00"),resultat.debutReel());
    }

    @Test void alternativeEnDepassement() {
        parties.demarrer(new PartieRequest(cible,2,2));
        reserver(source,"18:30",30);
        heure("18:28");
        assertTrue(service.propositions(id,30).options().isEmpty());
    }

    @Test void propositionPerimee() throws Exception {
        reserver(source,"18:45",30);
        assertEquals(2,service.propositions(id,30).options().size());
        reserver(cible,"18:40",20);
        mvc.perform(post("/api/parties/"+id+"/decisions").contentType("application/json").content("""
            {"choix":"PROLONGER","revision":"0","posteId":%d,"minutesDemandees":30,"minutes":30}
            """.formatted(cible))).andExpect(status().isConflict());
        assertTrue(service.historique(id).isEmpty());
        assertEquals(a("18:30"),parties.lire(id).finPrevue());
    }

    @ParameterizedTest @ValueSource(booleans={false,true})
    void liberation(boolean cloturer) {
        long transfert = prevoir().decision().id();
        if (cloturer) parties.cloturer(id);
        else service.traiter(id,transfert,false);
        assertEquals(TRANSFERT_ANNULE,parties.lire(id).decision().type());
        reserver(cible,"18:35",20);
        conflit(()->service.traiter(id,transfert,true));
    }

    @Test void arriveeTardive() {
        long transfert = prevoir().decision().id();
        heure("18:40");
        var jeu = service.traiter(id,transfert,true);
        assertEquals(a("19:00"),jeu.finPrevue());
        assertEquals(a("18:40"),jeu.decision().traiteLe());
    }

    @Test void transfertExpire() {
        long transfert = prevoir().decision().id();
        heure("19:00");
        conflit(()->service.traiter(id,transfert,true));
        assertEquals(LIBRE,postes.lire(cible).statut());
        assertEquals(a("19:00"),service.propositions(id,30).options().getFirst().debut());
    }

    @Test void posteToujoursOccupeALExecution() {
        long autre = parties.demarrer(new PartieRequest(cible,5,2)).id();
        long transfert = prevoir().decision().id();
        heure("18:31");
        conflit(()->service.traiter(id,transfert,true));
        parties.cloturer(autre);
        assertEquals(cible,service.traiter(id,transfert,true).posteId());
    }

    @Test void reporterPuisTerminer() {
        var attente = service.decider(id,new DecisionRequest(Choix.REPORTER,"0",null,null,null));
        assertEquals(REPORTER,attente.decision().type());
        var fin = service.decider(id,new DecisionRequest(Choix.TERMINER,attente.revision(),null,null,null));
        assertEquals(TERMINER,fin.decision().type());
        assertEquals(a("18:30"),fin.finPrevue());
        assertEquals(2,service.historique(id).size());
        heure("18:31");
        assertEquals(OCCUPE,postes.lire(source).statut());
    }

    @ParameterizedTest @ValueSource(strings={"0","-1","1.5"})
    void dureeInvalide(String valeur) throws Exception {
        mvc.perform(get("/api/parties/"+id+"/propositions?minutes="+valeur)).andExpect(status().isBadRequest());
    }

    @Test void transfertBloqueProlongationSurDestination() {
        long autre = parties.demarrer(new PartieRequest(cible,3,2)).id();
        prevoir();
        assertEquals(2,service.propositions(autre,15).minutesSurPlace());
        conflit(()->service.decider(autre,new DecisionRequest(Choix.PROLONGER,"0",cible,15,15)));
    }
}
