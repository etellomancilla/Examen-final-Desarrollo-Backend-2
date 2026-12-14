package com.petsalud.fidelizacion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservicio de fidelización y notificaciones de PetSalud (puerto 8084). */
@SpringBootApplication(scanBasePackages = "com.petsalud")
public class FidelizacionApplication {
    public static void main(String[] args) {
        SpringApplication.run(FidelizacionApplication.class, args);
    }
}
