package com.petsalud.comercial;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Microservicio comercial de PetSalud (puerto 8083): catálogo, inventario por sucursal, ventas, pedidos y reportes. */
@SpringBootApplication(scanBasePackages = "com.petsalud")
@EnableScheduling
public class ComercialApplication {
    public static void main(String[] args) {
        SpringApplication.run(ComercialApplication.class, args);
    }
}
