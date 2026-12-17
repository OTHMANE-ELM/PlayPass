package com.emsi.playpass.controller;

import com.emsi.playpass.dto.SuggestionResponse;
import com.emsi.playpass.enums.TypeActivite;
import com.emsi.playpass.service.SuggestionService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.*;

@RestController
public class SuggestionController {
    private final SuggestionService service;

    public SuggestionController(SuggestionService service) {
        this.service = service;
    }

    @Operation(summary="Accueillir un groupe sans bloquer de poste",
        description="Premier créneau complet dans l’horizon configuré (24 h par défaut), puis activité immédiate pendant l’attente. Les options absentes valent null. Les deux nombres doivent être entiers et positifs.")
    @GetMapping("/api/suggestions")
    public SuggestionResponse rechercher(@RequestParam TypeActivite typeActivite,
                                         @RequestParam int nombreJoueurs, @RequestParam int dureeMinutes) {
        return service.rechercher(typeActivite, nombreJoueurs, dureeMinutes);
    }
}
