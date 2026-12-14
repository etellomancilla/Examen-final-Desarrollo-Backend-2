package com.petsalud.usuarios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservicio de identidad de PetSalud (puerto 8081). */
@SpringBootApplication(scanBasePackages = "com.petsalud")
public class UsuariosApplication {
    public static void main(String[] args) {
        SpringApplication.run(UsuariosApplication.class, args);
    }
}
