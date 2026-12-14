package com.petsalud.comercial.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ConfiguracionGeneral {

    /** Reloj inyectable: las pruebas fijan la fecha de las ventas y pedidos. */
    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }
}
