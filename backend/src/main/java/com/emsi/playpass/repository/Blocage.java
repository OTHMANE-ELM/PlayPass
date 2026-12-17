package com.emsi.playpass.repository;

import java.time.LocalDateTime;

public record Blocage(Long posteId, LocalDateTime debut, LocalDateTime fin) {}
