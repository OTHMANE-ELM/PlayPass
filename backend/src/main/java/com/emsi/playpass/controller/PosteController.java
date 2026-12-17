package com.emsi.playpass.controller;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.enums.*;
import com.emsi.playpass.service.PosteService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.List;

@RestController
@RequestMapping("/api/postes")
public class PosteController {
    private final PosteService service;

    public PosteController(PosteService service) {
        this.service = service;
    }

    @Operation(summary="Lister les postes et combiner les filtres")
    @GetMapping
    public List<PosteResponse> liste(@RequestParam(required=false) TypeActivite type,
            @RequestParam(required=false) EtatTechnique etatTechnique,
            @RequestParam(defaultValue="") String recherche) {
        return service.liste(type, etatTechnique, recherche);
    }

    @Operation(summary="Consulter un poste")
    @GetMapping("/{id}")
    public PosteResponse lire(@PathVariable long id) {
        return service.lire(id);
    }

    @Operation(summary="Ajouter un poste")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PosteResponse creer(@Valid @RequestBody PosteRequest demande) {
        return service.creer(demande);
    }

    @Operation(summary="Modifier un poste")
    @PutMapping("/{id}")
    public PosteResponse modifier(@PathVariable long id, @Valid @RequestBody PosteRequest demande) {
        return service.modifier(id, demande);
    }

    @Operation(summary="Changer l’état technique")
    @PatchMapping("/{id}/etat")
    public PosteResponse etat(@PathVariable long id, @Valid @RequestBody EtatRequest demande) {
        return service.changerEtat(id, demande.etatTechnique());
    }

    @Operation(summary="Supprimer un poste")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable long id) {
        service.supprimer(id);
    }

    @Operation(summary="Compter les postes par état et activité")
    @GetMapping("/statistiques")
    public Statistiques statistiques() {
        return service.statistiques();
    }
}
