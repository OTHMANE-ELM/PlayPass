package com.emsi.playpass.controller;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.service.ProlongationService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/parties/{id}")
public class ProlongationController {
    private final ProlongationService service;

    public ProlongationController(ProlongationService service) {
        this.service = service;
    }

    @Operation(summary="Calculer les prolongations possibles sans bloquer les postes")
    @GetMapping("/propositions")
    public PropositionsResponse propositions(@PathVariable long id, @RequestParam int minutes) {
        return service.propositions(id, minutes);
    }

    @Operation(summary="Consulter le journal des décisions et des transferts")
    @GetMapping("/decisions")
    public List<DecisionResponse> historique(@PathVariable long id) {
        return service.historique(id);
    }

    @Operation(summary="Reporter, maintenir la fin ou confirmer une prolongation")
    @PostMapping("/decisions")
    public PartieResponse decider(@PathVariable long id, @Valid @RequestBody DecisionRequest demande) {
        return service.decider(id, demande);
    }

    @Operation(summary="Effectuer un transfert prévu sans décaler la fin validée")
    @PatchMapping("/transferts/{transfertId}/effectuer")
    public PartieResponse effectuer(@PathVariable long id, @PathVariable long transfertId) {
        return service.traiter(id, transfertId, true);
    }

    @Operation(summary="Annuler un transfert et libérer sa destination")
    @PatchMapping("/transferts/{transfertId}/annuler")
    public PartieResponse annuler(@PathVariable long id, @PathVariable long transfertId) {
        return service.traiter(id, transfertId, false);
    }
}
