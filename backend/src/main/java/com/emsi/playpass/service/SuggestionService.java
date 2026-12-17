package com.emsi.playpass.service;

import com.emsi.playpass.dto.SuggestionResponse;
import com.emsi.playpass.dto.SuggestionResponse.Option;
import com.emsi.playpass.entity.Poste;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.exception.ErreurMetier;
import com.emsi.playpass.repository.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class SuggestionService {
    private final DisponibiliteService salle;
    private final PosteRepository postes;
    private final PartieRepository parties;
    private final ReservationRepository reservations;
    private final DecisionPartieRepository decisions;
    private final int horizon;

    public SuggestionService(DisponibiliteService salle, PosteRepository postes, PartieRepository parties,
                             ReservationRepository reservations, DecisionPartieRepository decisions,
                             @Value("${playpass.suggestions.horizon-heures:24}") int horizon) {
        if (horizon < 1) throw new IllegalArgumentException("L’horizon doit être positif.");
        this.salle = salle;
        this.postes = postes;
        this.parties = parties;
        this.reservations = reservations;
        this.decisions = decisions;
        this.horizon = horizon;
    }

    @Transactional(readOnly=true)
    public SuggestionResponse rechercher(TypeActivite type, int joueurs, int minutes) {
        if (joueurs < 1) throw new ErreurMetier(BAD_REQUEST,"nombreJoueurs","Il faut au moins un joueur.");
        if (minutes < 1) throw new ErreurMetier(BAD_REQUEST,"dureeMinutes","La durée doit être positive.");
        var instant = salle.maintenant();
        var limite = instant.plusHours(horizon);
        var fins = new HashMap<Long,LocalDateTime>();
        for (var partie : parties.lister(StatutPartie.EN_COURS))
            fins.put(partie.getPoste().getId(), partie.getFinPrevue());

        var intervalles = new ArrayList<>(reservations.blocages(instant, limite));
        intervalles.addAll(decisions.blocages(instant, limite));
        intervalles.sort(Comparator.comparing(Blocage::debut));
        var parPoste = new HashMap<Long,List<Blocage>>();
        for (var b : intervalles) parPoste.computeIfAbsent(b.posteId(), k -> new ArrayList<>()).add(b);

        var compatibles = postes.findByNomContainingIgnoreCaseOrderById("").stream()
            .filter(p -> salle.incompatibilite(p, joueurs) == null).toList();
        Option principale = null;
        for (Poste p : compatibles) {
            if (p.getType() != type) continue;
            var finPartie = fins.get(p.getId());
            if (finPartie != null && !finPartie.isAfter(instant)) continue;
            var debut = finPartie == null ? instant : finPartie;
            // Avancer jusqu’à la fin de chaque obstacle, même si plusieurs se recouvrent.
            for (var b : parPoste.getOrDefault(p.getId(), List.of())) {
                if (!debut.plusMinutes(minutes).isAfter(b.debut())) break;
                if (b.fin().isAfter(debut)) debut = b.fin();
            }
            if (debut.plusMinutes(minutes).isAfter(limite)) continue;
            if (principale == null || debut.isBefore(principale.dateHeureDebut()))
                principale = option(p, instant, debut, minutes, finPartie != null);
        }

        Option alternative = null;
        if (principale != null && principale.attenteMinutes() > 0) {
            for (Poste p : compatibles) {
                if (p.getType() == type || fins.containsKey(p.getId())) continue;
                var fin = principale.dateHeureDebut();
                var liste = parPoste.get(p.getId());
                if (liste != null && liste.getFirst().debut().isBefore(fin)) fin = liste.getFirst().debut();
                long libre = Duration.between(instant, fin).toMinutes();
                if (libre > 0 && (alternative == null || libre > alternative.dureeMinutes()))
                    alternative = option(p, instant, instant, (int) Math.min(libre, Integer.MAX_VALUE), false);
            }
        }
        return new SuggestionResponse(instant, horizon, principale, alternative);
    }

    private Option option(Poste p, LocalDateTime instant, LocalDateTime debut, int minutes, boolean estimee) {
        var attente = Duration.between(instant, debut);
        long minutesAttente = attente.toMinutes();
        if (!attente.minusMinutes(minutesAttente).isZero()) minutesAttente++;
        return new Option(p.getId(), p.getNom(), p.getType(), debut, debut.plusMinutes(minutes),
            minutes, minutesAttente, estimee);
    }
}
