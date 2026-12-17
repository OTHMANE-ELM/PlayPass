package com.emsi.playpass.controller;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.service.*;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/encaissements")
public class EncaissementController {
    private final EncaissementService caisse;
    private final RecettesService recettes;
    private final ExportReglements csv;

    public EncaissementController(EncaissementService caisse, RecettesService recettes, ExportReglements csv) {
        this.caisse = caisse;
        this.recettes = recettes;
        this.csv = csv;
    }

    @Operation(summary="Historique filtré par dates de paiement incluses, activité, poste, mode, client et référence")
    @GetMapping
    public List<EncaissementResponse> historique(@ParameterObject FiltreReglements filtre) {
        return caisse.historique(filtre);
    }

    @Operation(summary="Parties terminées sans règlement, toutes dates")
    @GetMapping("/en-attente")
    public List<EncaissementResponse> attente() { return caisse.enAttente(); }

    @Operation(summary="Consulter le détail financier d’une partie")
    @GetMapping("/parties/{partieId}")
    public EncaissementResponse detail(@PathVariable long partieId) { return caisse.detail(partieId); }

    @Operation(summary="Enregistrer un règlement manuel au montant figé à la clôture",
        description="Aucune donnée bancaire. Une partie active ou déjà réglée entraîne un conflit 409.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EncaissementResponse encaisser(@Valid @RequestBody ReglementRequest demande) {
        return caisse.encaisser(demande);
    }

    @Operation(summary="Encaisser les parties sélectionnées clôturées aujourd’hui à Casablanca",
        description="Un règlement par partie. Total recalculé côté serveur. En cas de conflit, aucun règlement du groupe n’est conservé (409).")
    @PostMapping("/groupe")
    @ResponseStatus(HttpStatus.CREATED)
    public ReglementGroupeResponse groupe(@Valid @RequestBody ReglementGroupeRequest demande) {
        return caisse.encaisserGroupe(demande);
    }

    @Operation(summary="Recettes du jour choisi et impayés toutes dates confondues")
    @GetMapping("/statistiques")
    public Recettes statistiques(@RequestParam(required=false) LocalDate date) {
        return recettes.statistiques(date);
    }

    @Operation(summary="Sept jours de recettes jusqu’à la date incluse, aujourd’hui par défaut")
    @GetMapping("/evolution")
    public List<Recettes.Jour> evolution(@RequestParam(required=false) LocalDate date) {
        return recettes.evolution(date);
    }

    @Operation(summary="Recettes par activité pour la date choisie, aujourd’hui par défaut")
    @GetMapping("/par-activite")
    public List<Recettes.Activite> activites(@RequestParam(required=false) LocalDate date) {
        return recettes.parActivite(date);
    }

    @Operation(summary="Exporter l’historique filtré en CSV UTF-8 pour Excel")
    @GetMapping(value="/export", produces="text/csv;charset=UTF-8")
    public ResponseEntity<byte[]> exporter(@ParameterObject FiltreReglements filtre) {
        String fichier = "PlayPass_Recettes_" + recettes.jour(null) + ".csv";
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment().filename(fichier).build().toString())
            .body(csv.generer(caisse.historique(filtre)));
    }
}
