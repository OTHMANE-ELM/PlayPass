package com.emsi.playpass.controller;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.enums.StatutPartie;
import com.emsi.playpass.service.PartieService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import static org.springframework.http.HttpStatus.CREATED;

@RestController
@RequestMapping("/api/parties")
public class PartieController {
    private final PartieService service;

    public PartieController(PartieService service) {
        this.service = service;
    }

    @Operation(summary="Démarrer une partie sans réservation")
    @PostMapping
    @ResponseStatus(CREATED)
    public PartieResponse demarrer(@Valid @RequestBody PartieRequest demande) {
        return service.demarrer(demande);
    }

    @Operation(summary="Démarrer sur le créneau d’une réservation confirmée")
    @PostMapping("/reservation/{id}")
    @ResponseStatus(CREATED)
    public PartieResponse demarrerReservation(@PathVariable long id) {
        return service.demarrerReservation(id);
    }

    @Operation(summary="Lister les parties, éventuellement par statut")
    @GetMapping
    public List<PartieResponse> liste(@RequestParam(required=false) StatutPartie statut) {
        return service.liste(statut);
    }

    @Operation(summary="Consulter une partie et ses horaires réels")
    @GetMapping("/{id}")
    public PartieResponse lire(@PathVariable long id) {
        return service.lire(id);
    }

    @Operation(summary="Clôturer sans modifier une fin déjà enregistrée")
    @PatchMapping("/{id}/cloturer")
    public PartieResponse cloturer(@PathVariable long id) {
        return service.cloturer(id);
    }
}
