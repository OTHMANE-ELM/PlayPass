package com.emsi.playpass.service;

import com.emsi.playpass.dto.PlanningResponse;
import com.emsi.playpass.dto.PlanningResponse.*;
import com.emsi.playpass.entity.*;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.exception.ErreurMetier;
import com.emsi.playpass.repository.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.emsi.playpass.dto.PlanningResponse.Type.*;

@Service
public class PlanningService {
    private final PosteRepository postes;
    private final ReservationRepository reservations;
    private final PartieRepository parties;
    private final DecisionPartieRepository decisions;
    private final DisponibiliteService salle;

    public PlanningService(PosteRepository postes, ReservationRepository reservations, PartieRepository parties,
                           DecisionPartieRepository decisions, DisponibiliteService salle) {
        this.postes = postes;
        this.reservations = reservations;
        this.parties = parties;
        this.decisions = decisions;
        this.salle = salle;
    }

    @Transactional(readOnly=true)
    public PlanningResponse lire(LocalDate date, TypeActivite type, Long posteId) {
        var instant = salle.maintenant();
        if (date == null) date = instant.toLocalDate();
        if (date.getYear()<1000 || date.getYear()>9998 || (posteId!=null && posteId<=0))
            throw new ErreurMetier(HttpStatus.BAD_REQUEST,null,"Date ou identifiant de poste invalide.");
        var debut = date.atStartOfDay();
        var fin = debut.plusDays(1);
        Map<Long,Rangee> lignes = new LinkedHashMap<>();
        postes.findByNomContainingIgnoreCaseOrderById("").stream()
            .filter(p -> (type==null || p.getType()==type) && (posteId==null || posteId.equals(p.getId())))
            .sorted(Comparator.comparing(Poste::getType).thenComparing(Poste::getNom,String.CASE_INSENSITIVE_ORDER))
            .forEach(p -> lignes.put(p.getId(),new Rangee(p,debut,fin,instant)));

        var mouvements = new HashMap<Long,List<DecisionPartie>>();
        for (var d : decisions.transferts(debut,fin)) {
            var cible = lignes.get(d.getDestination().getId());
            boolean effectue = d.getType()==TypeDecision.TRANSFERT_EFFECTUE;
            if (effectue) mouvements.computeIfAbsent(d.getPartie().getId(),k -> new ArrayList<>()).add(d);
            // Une arrivée tardive laisse un intervalle protégé avant le déplacement réel.
            if (cible!=null) cible.transfert(d,effectue ? d.getTraiteLe() : d.getFin());
        }
        for (var p : parties.duJour(debut,fin)) {
            var depuis = p.getDebutReel();
            for (var d : mouvements.getOrDefault(p.getId(),List.of())) {
                var source = lignes.get(d.getSource().getId());
                if (source!=null) source.jeu(p,depuis,d.getTraiteLe(),"Vers " + d.getDestination().getNom());
                depuis = d.getTraiteLe();
            }
            var courant = lignes.get(p.getPoste().getId());
            if (courant!=null) courant.jeu(p,depuis,p.getFinReelle(),null);
        }
        for (var r : reservations.chercher(debut,fin,null,null,posteId,StatutReservation.CONFIRMEE,
                "","",Pageable.unpaged())) {
            var ligne = lignes.get(r.getPoste().getId());
            if (ligne!=null) ligne.reservation(r);
        }
        return new PlanningResponse(date,instant,lignes.values().stream().map(Rangee::resultat).toList());
    }

    private static LocalDateTime min(LocalDateTime a, LocalDateTime b) { return a.isBefore(b)?a:b; }
    private static LocalDateTime max(LocalDateTime a, LocalDateTime b) { return a.isAfter(b)?a:b; }

    private static class Rangee {
        final Poste poste;
        final LocalDateTime debut, fin, instant;
        final List<Evenement> liste = new ArrayList<>();
        final Map<Long,List<Evenement>> liees = new HashMap<>();
        final List<Evenement> occupations = new ArrayList<>();
        LocalDateTime estimation;
        LocalDateTime depassementDepuis;

        Rangee(Poste poste, LocalDateTime debut, LocalDateTime fin, LocalDateTime instant) {
            this.poste=poste;
            this.debut=debut;
            this.fin=fin;
            this.instant=instant;
        }

        void transfert(DecisionPartie d, LocalDateTime jusqua) {
            var a = max(debut,d.getDebut());
            var b = min(fin,jusqua);
            if (!a.isBefore(b)) return;
            var p = d.getPartie();
            var r = p.getReservation();
            liste.add(new Evenement(d.getId(),TRANSFERT,p.getId(),r==null?null:r.getId(),a,b,
                d.getDebut(),d.getFin(),d.getTraiteLe(),r==null?null:r.getNomClient(),p.getNombreJoueurs(),
                d.getType().name(),false,false,"Depuis " + d.getSource().getNom()));
        }

        void jeu(Partie p, LocalDateTime depuis, LocalDateTime sortie, String mouvement) {
            boolean active = sortie==null;
            boolean retard = active && !instant.isBefore(p.getFinPrevue());
            if (retard && fin.isAfter(instant)) depassementDepuis = depuis;
            else if (active && fin.isAfter(instant)) estimation = p.getFinPrevue();
            var a = max(debut,depuis);
            var b = min(fin,active ? max(instant,p.getFinPrevue()) : sortie);
            if (!a.isBefore(b)) return;
            var r = p.getReservation();
            String statut = retard && !b.isBefore(p.getFinPrevue()) ? "DEPASSEMENT" : active ? "EN_COURS" : "TERMINEE";
            var segment = new Evenement(p.getId(),PARTIE,p.getId(),r==null?null:r.getId(),a,b,
                p.getDebutReel(),p.getFinPrevue(),sortie,r==null?null:r.getNomClient(),
                p.getNombreJoueurs(),statut,active && fin.isAfter(instant) && !retard && !instant.isBefore(p.getFinPrevue().minusMinutes(5)),
                false,mouvement);
            liste.add(segment);
            occupations.add(segment);
            if (r!=null) liees.computeIfAbsent(r.getId(),k -> new ArrayList<>()).add(segment);
        }

        void reservation(Reservation r) {
            var a = max(debut,r.getDateHeureDebut());
            var b = min(fin,r.getDateHeureFin());
            for (var jeu : liees.getOrDefault(r.getId(),List.of())) {
                portion(r,a,min(b,jeu.debut()));
                a = max(a,jeu.fin());
            }
            portion(r,a,b);
        }

        void portion(Reservation r, LocalDateTime a, LocalDateTime b) {
            if (!a.isBefore(b)) return;
            boolean incertain = depassementDepuis!=null && b.isAfter(depassementDepuis);
            boolean chevauchement = occupations.stream().anyMatch(e ->
                !r.getId().equals(e.reservationId()) && e.debut().isBefore(b) && e.fin().isAfter(a));
            liste.add(new Evenement(r.getId(),RESERVATION,null,r.getId(),a,b,r.getDateHeureDebut(),
                r.getDateHeureFin(),null,r.getNomClient(),r.getNombreJoueurs(),r.getStatut().name(),
                false,incertain || chevauchement,incertain ? "Libération inconnue, partie en dépassement" :
                    chevauchement ? "Chevauchement avec une partie jouée" : null));
        }

        Ligne resultat() {
            liste.sort(Comparator.comparing(Evenement::debut).thenComparing(Evenement::fin));
            return new Ligne(poste.getId(),poste.getNom(),poste.getType(),poste.getEtatTechnique(),
                estimation,depassementDepuis!=null,liste);
        }
    }
}
