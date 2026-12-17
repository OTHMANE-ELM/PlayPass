package com.emsi.playpass;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.exception.ErreurMetier;
import com.emsi.playpass.service.*;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static com.emsi.playpass.enums.ModePaiement.*;
import static com.emsi.playpass.enums.TypeActivite.*;
import static com.emsi.playpass.enums.EtatTechnique.EN_SERVICE;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:reservations;MODE=MariaDB",
    "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create"})
@AutoConfigureMockMvc
@Transactional
class EncaissementTest {
    @Autowired TarificationService tarifs;
    @Autowired PosteService postes;
    @Autowired ReservationService reservations;
    @Autowired PartieService parties;
    @Autowired ProlongationService prolongations;
    @Autowired EncaissementService caisse;
    @Autowired RecettesService recettes;
    @Autowired EntityManager em;
    @Autowired MockMvc mvc;
    @MockitoBean Clock horloge;
    static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");
    static final LocalDateTime T = LocalDateTime.parse("2030-06-10T18:00");

    void avancer(int minutes) {
        when(horloge.instant()).thenReturn(T.plusMinutes(minutes).atZone(ZONE).toInstant());
    }

    @BeforeEach void init() {
        when(horloge.getZone()).thenReturn(ZONE);
        avancer(0);
    }

    long creer(String nom, TypeActivite type, int tarif) {
        return postes.creer(new PosteRequest(nom,type,BigDecimal.valueOf(tarif),EN_SERVICE,type==PS5?4:null,null)).id();
    }

    long demarrer() {
        return parties.demarrer(new PartieRequest(creer("Billard 01",BILLARD,40),60,4)).id();
    }

    long terminer() {
        long id = demarrer();
        avancer(45);
        parties.cloturer(id);
        return id;
    }

    void payer(long id, ModePaiement mode) { caisse.encaisser(new ReglementRequest(id,mode)); }

    void bilan(int total, int reste, int payees, int impayees) {
        var r = recettes.statistiques(null);
        assertEquals(0, r.totalEncaisse().compareTo(BigDecimal.valueOf(total)));
        assertEquals(0, r.resteAEncaisser().compareTo(BigDecimal.valueOf(reste)));
        assertEquals(payees,r.partiesPayees());
        assertEquals(impayees,r.partiesImpayees());
    }

    @ParameterizedTest
    @CsvSource({"40,1800,20.00","40,2700,30.00","40,5400,60.00","30,3600,30.00",
                "20,1740,9.67","40,2220,24.67","40,61,0.68","18,1,0.01","20,0,0.00"})
    void calcul(int tarif,int secondes,String attendu) {
        assertEquals(new BigDecimal(attendu),tarifs.calculer(BigDecimal.valueOf(tarif),T,
            T.plusSeconds(secondes).plusNanos(999999000)));
    }

    @Test void demonstration() throws Exception {
        bilan(0,0,0,0);
        long b = terminer();
        payer(b,ESPECES);
        avancer(60);
        long ps = parties.demarrer(new PartieRequest(creer("PS5 01",PS5,30),60,2)).id();
        avancer(120);
        parties.cloturer(ps);
        payer(ps,CARTE_BANCAIRE);
        long baby = parties.demarrer(new PartieRequest(creer("Baby-foot 01",BABY_FOOT,20),30,2)).id();
        avancer(150);
        parties.cloturer(baby);
        bilan(60,10,2,1);
        assertEquals(baby,caisse.enAttente().getFirst().partieId());
        assertEquals(30,recettes.statistiques(null).especes().intValueExact());
        assertEquals(30,recettes.statistiques(null).carteBancaire().intValueExact());
        payer(baby,ESPECES);
        bilan(70,0,3,0);
        var liste = recettes.parActivite(null);
        assertEquals(3,liste.size());
        for (var a : liste) assertEquals(a.activite()==BABY_FOOT?10:30,a.montant().intValueExact());
        mvc.perform(post("/api/encaissements").contentType("application/json")
            .content("{\"partieId\":"+b+",\"modePaiement\":\"ESPECES\"}"))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("Cette partie a déjà été réglée."));
        bilan(70,0,3,0);
    }

    @Test void tarifInitialEtClotureAnticipee() {
        long id = demarrer();
        postes.modifier(parties.lire(id).posteId(),new PosteRequest("Billard 01",BILLARD,
            new BigDecimal("80.00"),EN_SERVICE,null,null));
        avancer(30);
        assertEquals(new BigDecimal("20.00"),parties.cloturer(id).montant());
    }

    @Test void secondeClotureApresPaiement() {
        long id = terminer();
        payer(id,ESPECES);
        avancer(95);
        var p = parties.cloturer(id);
        assertEquals(T.plusMinutes(45),p.finReelle());
        assertEquals(new BigDecimal("30.00"),p.montant());
        assertEquals(StatutPaiement.PAYE,p.statutPaiement());
        assertEquals(StatutPaiement.PAYE,parties.liste(StatutPartie.TERMINEE).getFirst().statutPaiement());
    }

    @Test void depassement() {
        long id = demarrer();
        avancer(90);
        assertEquals(new BigDecimal("60.00"),parties.cloturer(id).montant());
    }

    @Test void prolongation() {
        long id = demarrer();
        prolongations.decider(id,new DecisionRequest(DecisionRequest.Choix.PROLONGER,"0",parties.lire(id).posteId(),30,30));
        avancer(90);
        assertEquals(new BigDecimal("60.00"),parties.cloturer(id).montant());
    }

    @Test void transfertAuTarifInitial() {
        long id = demarrer();
        long autre = creer("Billard 02",BILLARD,90);
        reservations.creer(new ReservationRequest("Client",null,parties.lire(id).posteId(),T.plusHours(1),
            60,2,null,StatutReservation.CONFIRMEE,null));
        var choix = prolongations.decider(id,new DecisionRequest(DecisionRequest.Choix.PROLONGER,"0",autre,30,30));
        avancer(60);
        prolongations.traiter(id,choix.decision().id(),true);
        avancer(90);
        assertEquals(new BigDecimal("60.00"),parties.cloturer(id).montant());
    }

    @Test void active() {
        long id = demarrer();
        assertNull(caisse.detail(id).montant());
        assertEquals(409,assertThrows(ErreurMetier.class,()->payer(id,ESPECES)).code.value());
    }

    @Test void inexistante() {
        assertEquals(404,assertThrows(ErreurMetier.class,()->payer(9999999,ESPECES)).code.value());
    }

    @Test void paiementLeLendemain() {
        long id = terminer();
        avancer(361);
        bilan(0,30,0,1);
        payer(id,CARTE_BANCAIRE);
        bilan(30,0,1,0);
        assertEquals(0,recettes.statistiques(T.toLocalDate()).partiesPayees());
        var jours = recettes.evolution(null);
        assertEquals(7,jours.size());
        assertEquals(T.toLocalDate().minusDays(5),jours.getFirst().date());
        assertTrue(jours.stream().limit(6).allMatch(j -> j.montant().signum()==0));
        assertEquals(30,jours.getLast().montant().intValueExact());
    }

    @Test void anciennePartieIncomplete() {
        long id = terminer();
        em.flush();
        em.createNativeQuery("update parties set montant=null where id=?1").setParameter(1,id).executeUpdate();
        em.clear();
        assertNull(caisse.detail(id).montant());
        assertEquals(1,recettes.statistiques(null).aVerifier());
        assertEquals(409,assertThrows(ErreurMetier.class,()->payer(id,ESPECES)).code.value());
    }

    @Test void aucuneRecettePourUneReservation() {
        var r = reservations.creer(new ReservationRequest("Client",null,creer("Jeu",BILLARD,50),T.plusHours(1),
            60,2,null,StatutReservation.CONFIRMEE,null));
        bilan(0,0,0,0);
        reservations.annuler(r.id(),r.version());
        bilan(0,0,0,0);
    }

    @Test void apiEtExportFiltre() throws Exception {
        long poste = creer("=1+1;\"Test\"",BILLARD,40);
        var r = reservations.creer(new ReservationRequest("Yassine",null,poste,T,60,2,null,StatutReservation.CONFIRMEE,null));
        long id = parties.demarrerReservation(r.id()).id();
        avancer(30);
        parties.cloturer(id);
        mvc.perform(post("/api/encaissements").contentType("application/json")
            .content("{\"partieId\":"+id+",\"modePaiement\":\"ESPECES\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.montant").value(20));
        String ref = caisse.detail(id).reference();
        var autre = parties.demarrer(new PartieRequest(creer("Autre",BABY_FOOT,20),30,2));
        avancer(60);
        parties.cloturer(autre.id());
        payer(autre.id(),CARTE_BANCAIRE);
        String filtres = "?nomClient=yas&reference="+ref.substring(3,12)+"&dateDebut=2030-06-10&dateFin=2030-06-10"
            +"&modePaiement=ESPECES&activite=BILLARD&posteId="+poste;
        mvc.perform(get("/api/encaissements"+filtres)).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].reference").value(ref));
        var csv = mvc.perform(get("/api/encaissements/export"+filtres)).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("\uFEFFRéférence;"));
        assertTrue(csv.contains("\"'=1+1;\"\"Test\"\"\""));
        assertTrue(csv.contains("20,00"));
        assertEquals(2,csv.lines().count());
        mvc.perform(get("/api/encaissements?dateDebut=2030-06-12&dateFin=2030-06-10")).andExpect(status().isBadRequest());
    }

    @Test void consultationAvantEtApresReglement() throws Exception {
        long id = terminer();
        String chemin = "/api/encaissements/parties/" + id;
        mvc.perform(get(chemin)).andExpect(status().isOk())
            .andExpect(jsonPath("$.statutPaiement").value("EN_ATTENTE"))
            .andExpect(jsonPath("$.montant").value(30));
        mvc.perform(get("/api/encaissements/en-attente")).andExpect(jsonPath("$[0].partieId").value(id));
        payer(id,CARTE_BANCAIRE);
        mvc.perform(get(chemin)).andExpect(jsonPath("$.statutPaiement").value("PAYE"))
            .andExpect(jsonPath("$.modePaiement").value("CARTE_BANCAIRE"));
        mvc.perform(get("/api/encaissements/en-attente")).andExpect(jsonPath("$.length()").value(0));
        for (String filtre : new String[]{"activite=PS5","modePaiement=ESPECES","nomClient=absent",
                "reference=ZZZZ","posteId=9999999","dateDebut=2030-06-11","dateFin=2030-06-09"})
            mvc.perform(get("/api/encaissements?"+filtre)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test void statistiquesHttpEtValidationMode() throws Exception {
        long id = terminer();
        mvc.perform(post("/api/encaissements").contentType("application/json")
            .content("{\"partieId\":"+id+",\"modePaiement\":\"CHEQUE\"}")).andExpect(status().isBadRequest());
        payer(id,ESPECES);
        mvc.perform(get("/api/encaissements/statistiques?date=2030-06-10"))
            .andExpect(jsonPath("$.totalEncaisse").value(30));
        mvc.perform(get("/api/encaissements/evolution?date=2030-06-10"))
            .andExpect(jsonPath("$.length()").value(7)).andExpect(jsonPath("$[6].montant").value(30));
        mvc.perform(get("/api/encaissements/par-activite"))
            .andExpect(jsonPath("$[0].montant").value(30));
    }

    @Test void montantImposeRefuse() throws Exception {
        mvc.perform(post("/api/encaissements").contentType("application/json")
            .content("{\"partieId\":1,\"modePaiement\":\"ESPECES\",\"montant\":1}"))
            .andExpect(status().isBadRequest());
    }

    private ReglementGroupeRequest groupe(String total, Long... ids) {
        return new ReglementGroupeRequest(List.of(ids), CARTE_BANCAIRE, new BigDecimal(total));
    }

    private long autrePartie() {
        long id = parties.demarrer(new PartieRequest(creer("Baby-foot 01",BABY_FOOT,20),60,2)).id();
        avancer(75);
        parties.cloturer(id);
        return id;
    }

    @Test void groupeDuJourEtStatistiques() throws Exception {
        long a = terminer(), b = autrePartie();
        mvc.perform(post("/api/encaissements/groupe").contentType("application/json").content("""
            {"partieIds":[%d,%d],"modePaiement":"ESPECES","totalAttendu":40}
            """.formatted(b,a)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.nombre").value(2))
            .andExpect(jsonPath("$.total").value(40));
        bilan(40,0,2,0);
        assertEquals(40,recettes.evolution(null).getLast().montant().intValueExact());
        assertEquals(ESPECES,caisse.detail(b).modePaiement());
        assertNotEquals(caisse.detail(a).reference(),caisse.detail(b).reference());
        assertThrows(ErreurMetier.class, () -> payer(a,ESPECES));
    }

    @Test void groupeSelectionPartielle() {
        long a = terminer(), b = autrePartie();
        caisse.encaisserGroupe(groupe("10", b));
        bilan(10,30,1,1);
        assertEquals(a,caisse.enAttente().getFirst().partieId());
        assertEquals(CARTE_BANCAIRE,caisse.detail(b).modePaiement());
    }

    @Test void groupeRefuseLaVeilleAuMinuitDeCasablanca() {
        long a = terminer();
        avancer(360);
        assertThrows(ErreurMetier.class, () -> caisse.encaisserGroupe(groupe("30",a)));
        bilan(0,30,0,1);
    }

    @Test void groupeRefusePartieActive() {
        long a = demarrer();
        assertThrows(ErreurMetier.class, () -> caisse.encaisserGroupe(groupe("0",a)));
    }

    @Test void groupeDejaPayeSansPaiementPartiel() {
        long a = terminer(), b = autrePartie();
        payer(b,ESPECES);
        var erreur = assertThrows(ErreurMetier.class, () -> caisse.encaisserGroupe(groupe("40",a,b)));
        assertEquals(409,erreur.code.value());
        bilan(10,30,1,1);
        assertNull(caisse.detail(a).reference());
    }

    @Test void groupeRefuseDoublons() {
        long a = terminer();
        assertThrows(ErreurMetier.class, () -> caisse.encaisserGroupe(groupe("60",a,a)));
        bilan(0,30,0,1);
    }

    @Test void groupeVide() throws Exception {
        mvc.perform(post("/api/encaissements/groupe").contentType("application/json").content("""
            {"partieIds":[],"modePaiement":"ESPECES","totalAttendu":0}
            """)).andExpect(status().isBadRequest());
    }

    @Test void groupeTotalEnCentimes() {
        long a = demarrer();
        avancer(1);
        parties.cloturer(a);
        long b = parties.demarrer(new PartieRequest(creer("Baby-foot 01",BABY_FOOT,20),60,2)).id();
        avancer(2);
        parties.cloturer(b);
        var resultat = caisse.encaisserGroupe(groupe("1",a,b));
        assertEquals(new BigDecimal("1.00"),resultat.total());
    }

    @Test void groupeTotalModifie() {
        long a = terminer();
        assertThrows(ErreurMetier.class, () -> caisse.encaisserGroupe(groupe("29.99",a)));
        bilan(0,30,0,1);
    }

    @Test void groupeMontantIncoherent() {
        long a = terminer();
        em.flush();
        em.createNativeQuery("update parties set montant=1 where id=?1").setParameter(1,a).executeUpdate();
        em.clear();
        assertThrows(ErreurMetier.class, () -> caisse.encaisserGroupe(groupe("1",a)));
        assertNull(caisse.detail(a).reference());
    }
}
