package com.emsi.playpass;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.dto.PlanningResponse.*;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static com.emsi.playpass.enums.TypeActivite.*;
import static com.emsi.playpass.enums.EtatTechnique.*;
import static com.emsi.playpass.enums.StatutReservation.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:reservations;MODE=MariaDB",
    "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create"})
@AutoConfigureMockMvc
@Transactional
class PlanningTest {
    @Autowired PlanningService planning;
    @Autowired PosteService postes;
    @Autowired ReservationService reservations;
    @Autowired PartieService parties;
    @Autowired ProlongationService prolongations;
    @Autowired EncaissementService caisse;
    @Autowired RecettesService recettes;
    @Autowired SuggestionService accueil;
    @Autowired MockMvc mvc;
    @MockitoBean Clock horloge;
    static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");
    static final LocalDateTime T = LocalDateTime.parse("2030-06-10T18:00");
    long source;

    void avancer(int minutes) {
        when(horloge.instant()).thenReturn(T.plusMinutes(minutes).atZone(ZONE).toInstant());
    }

    @BeforeEach void init() {
        when(horloge.getZone()).thenReturn(ZONE);
        avancer(0);
        source = creer("Billard 02",BILLARD);
    }

    long creer(String nom,TypeActivite type) {
        return postes.creer(new PosteRequest(nom,type,new BigDecimal("40.00"),EN_SERVICE,null,null)).id();
    }

    ReservationRequest demande(long poste,int debut,int duree,StatutReservation statut,Long version) {
        return new ReservationRequest("Yassine",null,poste,T.plusMinutes(debut),duree,2,null,statut,version);
    }

    ReservationResponse reserver(int debut,int duree) {
        return reservations.creer(demande(source,debut,duree,CONFIRMEE,null));
    }

    Ligne ligne(long id,int jour) {
        return planning.lire(T.toLocalDate().plusDays(jour),null,id).postes().getFirst();
    }

    List<Evenement> liste() { return ligne(source,0).evenements(); }
    long jouer() { return parties.demarrer(new PartieRequest(source,30,2)).id(); }

    @Test void jourVide() {
        assertTrue(liste().isEmpty());
        assertEquals(T,planning.lire(null,null,null).heureServeur());
    }

    @Test void dureeExacte() {
        var r = reserver(17,90);
        var e = liste().getFirst();
        assertEquals(r.id(),e.id());
        assertEquals(T.plusMinutes(17),e.debut());
        assertEquals(T.plusMinutes(107),e.fin());
        assertEquals("Yassine",e.nomClient());
    }

    @Test void activeEtEstimation() {
        jouer();
        avancer(25);
        assertTrue(liste().getFirst().finImminente());
        assertEquals(T.plusMinutes(30),ligne(source,0).estimeeApres());
        assertEquals("EN_COURS",liste().getFirst().statut());
    }

    @Test void clotureAnticipee() {
        var id = jouer();
        avancer(12);
        parties.cloturer(id);
        assertEquals(T.plusMinutes(12),liste().getFirst().fin());
        assertEquals("TERMINEE",liste().getFirst().statut());
    }

    @Test void enAttenteEtAnnulee() {
        var r = reserver(20,30);
        reservations.annuler(r.id(),r.version());
        reservations.creer(demande(source,20,30,EN_ATTENTE,null));
        assertTrue(liste().isEmpty());
    }

    @Test void consecutives() {
        reserver(0,60);
        reserver(60,60);
        assertEquals(2,liste().size());
        assertEquals(liste().getFirst().fin(),liste().getLast().debut());
        assertFalse(liste().getLast().conflit());
    }

    @Test void reservationMinuit() {
        reserver(345,30);
        assertEquals(T.plusMinutes(360),liste().getFirst().fin());
        var lendemain = ligne(source,1).evenements().getFirst();
        assertEquals(T.plusMinutes(360),lendemain.debut());
        assertEquals(T.plusMinutes(375),lendemain.fin());
    }

    @Test void partieMinuit() {
        avancer(350);
        var id = jouer();
        avancer(390);
        parties.cloturer(id);
        assertEquals(T.plusMinutes(360),liste().getFirst().fin());
        assertEquals(T.plusMinutes(390),ligne(source,1).evenements().getFirst().fin());
    }

    @Test void prolongation() {
        long id = jouer();
        prolongations.decider(id,new DecisionRequest(DecisionRequest.Choix.PROLONGER,"0",source,30,30));
        assertEquals(1,liste().size());
        assertEquals(T.plusHours(1),liste().getFirst().fin());
    }

    @Test void scenarioProlongationEtTransfert() {
        long destination = creer("Billard 01",BILLARD);
        long id = jouer();
        reserver(45,60);
        avancer(25);
        var choix = prolongations.propositions(id,30);
        assertEquals(15,choix.minutesSurPlace());
        assertEquals(destination,choix.options().getLast().posteId());
        var p = prolongations.decider(id,new DecisionRequest(DecisionRequest.Choix.PROLONGER,
            choix.revision(),destination,30,30));
        var prevu = ligne(destination,0).evenements().getFirst();
        assertEquals(Type.TRANSFERT,prevu.type());
        assertEquals(T.plusMinutes(30),prevu.debut());
        assertEquals(T.plusMinutes(60),prevu.fin());
        avancer(30);
        prolongations.traiter(id,p.decision().id(),true);
        assertEquals(T.plusMinutes(30),liste().getFirst().fin());
        assertEquals(Type.PARTIE,ligne(destination,0).evenements().getFirst().type());
        assertEquals(1,ligne(destination,0).evenements().size());
        avancer(53);
        parties.cloturer(id);
        assertEquals(T.plusMinutes(53),ligne(destination,0).evenements().getFirst().fin());
    }

    @Test void transfertTardif() {
        long dest = creer("Billard 01",BILLARD);
        long id = jouer();
        reserver(45,60);
        var p = prolongations.decider(id,new DecisionRequest(DecisionRequest.Choix.PROLONGER,"0",dest,30,30));
        avancer(33);
        prolongations.traiter(id,p.decision().id(),true);
        assertEquals(T.plusMinutes(33),liste().getFirst().fin());
        var l = ligne(dest,0).evenements();
        assertEquals(2,l.size());
        assertEquals(l.getFirst().fin(),l.getLast().debut());
        assertEquals(T.plusMinutes(33),l.getLast().debut());
    }

    @Test void depassement() {
        jouer();
        reserver(30,30);
        avancer(40);
        assertEquals("DEPASSEMENT",liste().getFirst().statut());
        assertTrue(liste().getLast().conflit());
        assertTrue(ligne(source,1).liberationInconnue());
    }

    @Test void conflitHistorique() {
        long id = jouer();
        reserver(30,30);
        avancer(40);
        parties.cloturer(id);
        assertTrue(liste().getLast().conflit());
        assertFalse(ligne(source,0).liberationInconnue());
    }

    @Test void transfertAnnule() {
        long dest = creer("Billard 01",BILLARD);
        long id = jouer();
        reserver(45,60);
        var p = prolongations.decider(id,new DecisionRequest(DecisionRequest.Choix.PROLONGER,"0",dest,30,30));
        prolongations.traiter(id,p.decision().id(),false);
        assertTrue(ligne(dest,0).evenements().isEmpty());
    }

    @Test void horsService() {
        postes.changerEtat(source,HORS_SERVICE);
        assertEquals(HORS_SERVICE,ligne(source,0).etatTechnique());
        assertTrue(ligne(source,-1).evenements().isEmpty());
    }

    @Test void filtresEtApi() throws Exception {
        creer("Baby-foot 01",BABY_FOOT);
        reserver(30,90);
        mvc.perform(get("/api/planning?date=2030-06-10&typeActivite=BILLARD&posteId="+source))
            .andExpect(status().isOk()).andExpect(jsonPath("$.postes.length()").value(1))
            .andExpect(jsonPath("$.postes[0].evenements[0].statut").value("CONFIRMEE"));
        assertTrue(planning.lire(null,BABY_FOOT,source).postes().isEmpty());
        mvc.perform(get("/api/planning?date=invalide")).andExpect(status().isBadRequest());
    }

    @Test void modificationEtDates() {
        var r = reserver(45,45);
        assertEquals(T.plusMinutes(45),liste().getFirst().debut());
        reservations.modifier(r.id(),demande(source,1440,60,CONFIRMEE,r.version()));
        assertTrue(liste().isEmpty());
        assertTrue(ligne(source,-1).evenements().isEmpty());
        assertEquals(T.plusDays(1),ligne(source,1).evenements().getFirst().debut());
    }

    @Test void scenarioReservationPaiementEtPortions() {
        var demande = reservations.creer(demande(source,0,60,EN_ATTENTE,null));
        var r = reservations.confirmer(demande.id(),demande.version());
        avancer(5);
        var p = parties.demarrerReservation(r.id());
        assertEquals(2,liste().size());
        avancer(50);
        assertEquals(new BigDecimal("30.00"),parties.cloturer(p.id()).montant());
        var l = liste();
        assertEquals(3,l.size());
        assertEquals(l.get(0).fin(),l.get(1).debut());
        assertEquals(l.get(1).fin(),l.get(2).debut());
        assertEquals(60,l.stream().mapToLong(e -> Duration.between(e.debut(),e.fin()).toMinutes()).sum());
        caisse.encaisser(new ReglementRequest(p.id(),ModePaiement.ESPECES));
        assertEquals(30,recettes.statistiques(null).totalEncaisse().intValueExact());
    }

    @Test void scenarioAccueil() {
        var premier = creer("Billard 01",BILLARD);
        var baby = creer("Baby-foot 01",BABY_FOOT);
        jouer();
        parties.demarrer(new PartieRequest(premier,15,2));
        reservations.creer(demande(premier,35,90,CONFIRMEE,null));
        reservations.creer(demande(baby,20,60,CONFIRMEE,null));
        var s = accueil.rechercher(BILLARD,2,60);
        assertEquals(source,s.principale().posteId());
        assertEquals(30,s.principale().attenteMinutes());
        assertEquals(20,s.alternative().dureeMinutes());
        assertEquals(baby,s.alternative().posteId());
    }
}
