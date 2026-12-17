package com.emsi.playpass.mapper;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.entity.*;
import java.time.*;

public class ReservationMapper {
    public static void appliquer(Reservation r, ReservationRequest d, Poste p, LocalDateTime fin) {
        r.setNomClient(d.nomClient());
        r.setTelephoneClient(d.telephoneClient());
        r.setPoste(p);
        r.setDateHeureDebut(d.dateHeureDebut());
        r.setDateHeureFin(fin);
        r.setNombreJoueurs(d.nombreJoueurs());
        r.setCommentaire(d.commentaire());
    }

    public static ReservationResponse reponse(Reservation r, LocalDateTime maintenant, boolean utilisee) {
        boolean demarrable = !utilisee && r.getStatut() == com.emsi.playpass.enums.StatutReservation.CONFIRMEE
            && !maintenant.isBefore(r.getDateHeureDebut()) && maintenant.isBefore(r.getDateHeureFin());
        Poste p = r.getPoste();
        return new ReservationResponse(r.getId(), r.getVersion(), r.getNomClient(), r.getTelephoneClient(),
            p.getId(), p.getNom(), p.getType(), r.getDateHeureDebut(), r.getDateHeureFin(),
            Duration.between(r.getDateHeureDebut(), r.getDateHeureFin()).toMinutes(), r.getNombreJoueurs(),
            r.getStatut(), !r.getDateHeureFin().isAfter(maintenant), utilisee, demarrable, r.getCommentaire(),
            r.getDateCreation(), r.getDateModification(), r.getDateAnnulation());
    }
}
