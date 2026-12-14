package com.petsalud.gateway;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.net.ServerSocket;

/** Con un microservicio caído, el circuit breaker del gateway responde 503 con el formato de error de PetSalud. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("API Gateway: circuit breaker cuando un servicio no responde")
class GatewayRespaldoTest {

    @Autowired private WebTestClient web;

    /** Puerto libre en el que no escucha nadie: simula ms-fidelizacion detenido. */
    private static int puertoSinServicio() {
        try (ServerSocket s = new ServerSocket(0)) {
            return s.getLocalPort();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void urls(DynamicPropertyRegistry r) {
        r.add("petsalud.servicios.fidelizacion-url", () -> "http://127.0.0.1:" + puertoSinServicio());
    }

    @Test
    @DisplayName("ms-fidelizacion caído -> 503 con mensaje claro, también cuando el circuito ya se abrió")
    void servicioCaido() {
        for (int i = 0; i < 7; i++) {
            web.get().uri("/api/recompensas/usuario/5/saldo").exchange()
                    .expectStatus().isEqualTo(503)
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(503)
                    .jsonPath("$.error").isEqualTo("Service Unavailable")
                    .jsonPath("$.mensaje").isEqualTo("ms-fidelizacion no está disponible en este momento. Intente nuevamente en unos minutos");
        }
    }
}
