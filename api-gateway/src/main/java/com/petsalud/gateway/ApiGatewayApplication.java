package com.petsalud.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway de PetSalud (puerto 8080): único punto de entrada para los clientes.
 * Enruta a ms-usuarios, ms-clinica, ms-comercial y ms-fidelizacion, no expone las rutas internas
 * entre servicios y publica la documentación OpenAPI de todos en un solo Swagger UI.
 * La autenticación JWT la valida cada microservicio (defensa en profundidad).
 */
@SpringBootApplication
public class ApiGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
