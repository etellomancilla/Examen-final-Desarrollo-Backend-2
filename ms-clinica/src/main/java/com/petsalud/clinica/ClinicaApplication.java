package com.petsalud.clinica;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Microservicio clínico de PetSalud (puerto 8082). Habilita la tarea programada de recordatorios. */
@SpringBootApplication(scanBasePackages = "com.petsalud")
@EnableScheduling
public class ClinicaApplication {
    public static void main(String[] args) {
        SpringApplication.run(ClinicaApplication.class, args);
    }
}
