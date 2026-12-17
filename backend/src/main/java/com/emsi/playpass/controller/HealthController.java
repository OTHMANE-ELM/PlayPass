package com.emsi.playpass.controller;

import io.swagger.v3.oas.annotations.Operation;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
public class HealthController {
    private final JdbcTemplate jdbc;

    public HealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Operation(summary="Vérifier la connexion à la base")
    @GetMapping("/api/health")
    public Map<String,String> health() {
        jdbc.queryForObject("SELECT 1", Integer.class);
        return Map.of("statut", "OK");
    }
}
