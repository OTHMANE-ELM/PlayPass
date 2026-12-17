package com.emsi.playpass.service;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.dto.PropositionsResponse.Option;
import com.emsi.playpass.entity.*;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.exception.ErreurMetier;
import com.emsi.playpass.mapper.PartieMapper;
import com.emsi.playpass.repository.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static com.emsi.playpass.enums.TypeDecision.*;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional(isolation=Isolation.READ_COMMITTED)
public class ProlongationService {
    private final PartieRepository parties;
    private final DecisionPartieRepository decisions;
    private final PosteRepository postes;
    private final ReservationRepository reservations;
    private final DisponibiliteService salle;

    public ProlongationService(PartieRepository parties, DecisionPartieRepository decisions,
            PosteRepository postes, ReservationRepository reservations, DisponibiliteService salle) {
        this.parties = parties;
        this.decisions = decisions;
        this.postes = postes;
        this.reservations = reservations;
        this.salle = salle;
    }

    private ErreurMetier absente() {
        return new ErreurMetier(NOT_FOUND, null, "La partie demandée est introuvable.");
    }

    private ErreurMetier conflit() {
        return new ErreurMetier(CONFLICT, null, "La situation a changé. Recalculez les propositions.");
    }

    record Contexte(Partie partie, Poste cible, DecisionPartie decision) {
        String revision() { return decision == null ? "0" : decision.revision(); }

        void verifierActive() {
            if (partie.getStatut() != StatutPartie.EN_COURS)
                throw new ErreurMetier(CONFLICT, null, "Cette partie est déjà terminée.");
        }

        void verifierSansTransfert(LocalDateTime instant) {
            verifierActive();
            if (decision != null && decision.enAttente(instant))
                throw new ErreurMetier(CONFLICT, null, "Un transfert est déjà prévu. Effectuez-le ou annulez-le.");
        }
    }

    private Contexte verrouiller(long id, Long destination) {
        // Lire uniquement les identifiants avant les verrous pour ne pas garder une entité périmée.
        long source = parties.posteDe(id).orElseThrow(this::absente);
        Poste cible = salle.verrouillerPostes(source, destination == null ? source : destination);
        Partie partie = parties.verrouiller(id).orElseThrow(this::absente);
        if (partie.getPoste().getId() != source) throw conflit();
        return new Contexte(partie, cible, decisions.findFirstByPartieIdOrderByIdDesc(id).orElse(null));
    }

    Contexte verrouillerPourCloture(long id) {
        Long destination = decisions.destinationPrevue(id, salle.maintenant()).orElse(null);
        var contexte = verrouiller(id, destination);
        var d = contexte.decision();
        if (d != null && d.enAttente(salle.maintenant()) && !d.getDestination().getId().equals(destination))
            throw new ErreurMetier(CONFLICT, null, "Un transfert vient d’être planifié. Actualisez puis confirmez la clôture.");
        return contexte;
    }

    @Transactional(readOnly=true)
    public List<DecisionResponse> historique(long id) {
        if (!parties.existsById(id)) throw absente();
        return decisions.findByPartieIdOrderByIdDesc(id).stream().map(DecisionResponse::de).toList();
    }

    @Transactional(readOnly=true)
    public PropositionsResponse propositions(long id, int minutes) {
        var partie = parties.findById(id).orElseThrow(this::absente);
        var contexte = new Contexte(partie, partie.getPoste(),
            decisions.findFirstByPartieIdOrderByIdDesc(id).orElse(null));
        var instant = salle.maintenant();
        contexte.verifierSansTransfert(instant);
        return calculer(contexte, minutes, instant);
    }

    private PropositionsResponse calculer(Contexte contexte, int minutes, LocalDateTime instant) {
        Partie p = contexte.partie();
        Poste source = p.getPoste();
        var debut = p.getFinPrevue().isAfter(instant) ? p.getFinPrevue() : instant;
        var fin = debut.plusMinutes(minutes);
        if (minutes <= 0 || fin.getYear() > 9999)
            throw new ErreurMetier(BAD_REQUEST, "minutes", "Saisissez un nombre entier de minutes positif et valide.");

        LocalDateTime reservation = reservations.prochaine(source.getId(), debut);
        LocalDateTime transfert = decisions.prochain(source.getId(), debut);
        boolean transfertPremier = transfert != null && (reservation == null || transfert.isBefore(reservation));
        LocalDateTime limite = transfertPremier ? transfert : reservation;
        String motif = null;
        int accord = minutes;
        if (limite != null && limite.isBefore(fin)) {
            accord = (int) Math.max(0, Duration.between(debut, limite).toMinutes());
            motif = transfertPremier ? "Un transfert est prévu sur ce poste." : "Une réservation confirmée limite ce créneau.";
        }
        if (salle.incompatibilite(source, p.getNombreJoueurs()) != null) {
            motif = "Ce poste n’est plus compatible avec le groupe.";
            accord = 0;
        }

        List<Option> options = new ArrayList<>();
        if (accord > 0)
            options.add(new Option(source.getId(),source.getNom(),true,debut,debut.plusMinutes(accord),accord));
        if (accord < minutes) {
            Set<Long> indisponibles = salle.blocages(debut, fin, null, null);
            indisponibles.addAll(parties.indisponibles(instant, debut, null));
            for (Poste autre : postes.findByNomContainingIgnoreCaseOrderById("")) {
                if (!autre.getId().equals(source.getId()) && compatible(p, autre)
                        && !indisponibles.contains(autre.getId()))
                    options.add(new Option(autre.getId(),autre.getNom(),false,debut,fin,minutes));
            }
        }
        return new PropositionsResponse(contexte.revision(),minutes,accord,motif,options);
    }

    private boolean compatible(Partie partie, Poste poste) {
        return poste.getType() == partie.getActivite()
            && salle.incompatibilite(poste, partie.getNombreJoueurs()) == null;
    }

    public PartieResponse decider(long id, DecisionRequest demande) {
        boolean prolonger = demande.choix() == DecisionRequest.Choix.PROLONGER;
        if (prolonger && (demande.posteId()==null || demande.minutesDemandees()==null || demande.minutes()==null))
            throw new ErreurMetier(BAD_REQUEST, null, "Sélectionnez une proposition complète.");
        var contexte = verrouiller(id, prolonger ? demande.posteId() : null);
        var instant = salle.maintenant();
        contexte.verifierSansTransfert(instant);
        if (!demande.revision().equals(contexte.revision())) throw conflit();

        Partie partie = contexte.partie();
        var decision = new DecisionPartie(partie, TypeDecision.valueOf(demande.choix().name()), instant);
        if (prolonger) {
            // Recalcul sous verrou : ne jamais réduire ou déplacer silencieusement une option choisie.
            var option = calculer(contexte, demande.minutesDemandees(), instant).options().stream()
                .filter(o -> o.posteId().equals(demande.posteId()) && o.minutes()==demande.minutes())
                .findFirst().orElseThrow(this::conflit);
            decision.planifier(contexte.cible(), demande.minutesDemandees(), option.debut(), option.fin());
            if (option.surPlace()) partie.prolonger(contexte.cible(), option.fin());
        } else if (instant.isBefore(partie.getFinPrevue().minusMinutes(5)) || !instant.isBefore(partie.getFinPrevue())) {
            throw new ErreurMetier(CONFLICT, null, "Cette décision se prend dans les cinq dernières minutes.");
        }
        decisions.saveAndFlush(decision);
        return reponse(partie, decision, instant);
    }

    public PartieResponse traiter(long id, long transfertId, boolean executer) {
        long destination = decisions.destination(id, transfertId).orElseThrow(this::conflit);
        var contexte = verrouiller(id, destination);
        contexte.verifierActive();
        var decision = contexte.decision();
        var instant = salle.maintenant();
        if (decision == null || decision.getId() != transfertId || decision.getType() != TRANSFERT_PREVU)
            throw conflit();
        if (!decision.enAttente(instant))
            throw new ErreurMetier(CONFLICT, null, "Le créneau de transfert a expiré. Recalculez les propositions.");
        if (executer) {
            if (instant.isBefore(decision.getDebut()))
                throw new ErreurMetier(CONFLICT, null, "Le créneau de transfert n’a pas encore commencé.");
            if (!compatible(contexte.partie(), contexte.cible())
                || parties.joueursActifs(destination).isPresent()
                || salle.blocages(instant,decision.getFin(),null,transfertId).contains(destination))
                throw new ErreurMetier(CONFLICT, null,
                    "La destination n’est pas disponible. Annulez ce transfert pour recalculer les propositions.");
            contexte.partie().prolonger(contexte.cible(), decision.getFin());
        }
        decision.traiter(executer, instant);
        decisions.flush();
        return reponse(contexte.partie(), decision, instant);
    }

    private PartieResponse reponse(Partie p, DecisionPartie decision, LocalDateTime instant) {
        boolean conflit = salle.reserves(instant).contains(p.getPoste().getId());
        return PartieMapper.reponse(p, instant, conflit, decision);
    }
}
