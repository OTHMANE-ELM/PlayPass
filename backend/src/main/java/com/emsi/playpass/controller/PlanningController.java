package com.emsi.playpass.controller;

import com.emsi.playpass.dto.PlanningResponse;
import com.emsi.playpass.enums.TypeActivite;
import com.emsi.playpass.service.PlanningService;
import io.swagger.v3.oas.annotations.Operation;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.*;

@RestController
public class PlanningController {
    private final PlanningService service;

    public PlanningController(PlanningService service) { this.service = service; }

    @GetMapping("/api/planning")
    @Operation(summary="Planning journalier des postes de la salle",
        description="Date locale de Casablanca, aujourd’hui par défaut. Filtres cumulables. Les segments sont bornés à la journée. L’état technique est celui connu à la consultation.")
    public PlanningResponse lire(@RequestParam(required=false) LocalDate date,
                                  @RequestParam(required=false) TypeActivite typeActivite,
                                  @RequestParam(required=false) Long posteId) {
        return service.lire(date,typeActivite,posteId);
    }
}
