package com.emsi.playpass.config;

import java.time.*;
import org.springframework.context.annotation.*;

@Configuration
public class TempsConfig {
    @Bean
    Clock horloge() {
        return Clock.system(ZoneId.of("Africa/Casablanca"));
    }
}
