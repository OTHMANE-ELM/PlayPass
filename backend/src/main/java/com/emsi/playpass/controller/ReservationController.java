package com.emsi.playpass.controller;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.service.*;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.time.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {
    private final ReservationService service;
    private final DisponibiliteService disponibilite;

    public ReservationController(ReservationService service, DisponibiliteService disponibilite) {
        this.service = service;
        this.disponibilite = disponibilite;
    }

    @Operation(summary="Lister les réservations par date, poste, activité, statut et client")
    @GetMapping
    public List<ReservationResponse> liste(@RequestParam(required=false) LocalDate date,
            @RequestParam(required=false) TypeActivite typeActivite, @RequestParam(required=false) Long posteId,
            @RequestParam(required=false) StatutReservation statut, @RequestParam(defaultValue="") String nomClient,
            @RequestParam(defaultValue="") String telephoneClient, @RequestParam(defaultValue="false") boolean prochaines) {
        return service.liste(date, typeActivite, posteId, statut, nomClient, telephoneClient, prochaines);
    }

    @Operation(summary="Consulter une réservation")
    @GetMapping("/{id}")
    public ReservationResponse lire(@PathVariable long id) {
        return service.lire(id);
    }

    @Operation(summary="Créer une réservation en attente ou confirmée")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse creer(@Valid @RequestBody ReservationRequest demande) {
        return service.creer(demande);
    }

    @Operation(summary="Modifier une réservation en conservant son statut")
    @PutMapping("/{id}")
    public ReservationResponse modifier(@PathVariable long id, @Valid @RequestBody ReservationRequest demande) {
        return service.modifier(id, demande);
    }

    @Operation(summary="Confirmer après contrôle du créneau")
    @PatchMapping("/{id}/confirmer")
    public ReservationResponse confirmer(@PathVariable long id, @RequestParam(required=false) Long version) {
        return service.confirmer(id, version);
    }

    @Operation(summary="Annuler et libérer le créneau")
    @PatchMapping("/{id}/annuler")
    public ReservationResponse annuler(@PathVariable long id, @RequestParam(required=false) Long version) {
        return service.annuler(id, version);
    }

    @Operation(summary="Vérifier les postes et les motifs d’indisponibilité")
    @GetMapping("/disponibilites")
    public List<DisponibiliteResponse> disponibilites(@RequestParam TypeActivite typeActivite,
            @RequestParam LocalDateTime dateHeureDebut, @RequestParam int dureeMinutes,
            @RequestParam int nombreJoueurs, @RequestParam(required=false) Long reservationId) {
        return disponibilite.rechercher(typeActivite, dateHeureDebut, dureeMinutes, nombreJoueurs, reservationId);
    }

    @Operation(summary="Compter les réservations qui intersectent la journée")
    @GetMapping("/statistiques")
    public ReservationStatistiquesResponse statistiques(@RequestParam(required=false) LocalDate date) {
        return service.statistiques(date);
    }
}
