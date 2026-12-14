package com.petsalud.clinica.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ConfiguracionGeneral {

    /** Reloj inyectable: permite probar horarios de atención y recordatorios con una fecha fija. */
    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }
}
