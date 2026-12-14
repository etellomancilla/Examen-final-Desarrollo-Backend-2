package com.petsalud.gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;

/**
 * Levanta cuatro servidores HTTP de prueba que hacen de microservicios y verifica que el gateway
 * envíe cada ruta al servicio correcto, propague las cabeceras y no publique las rutas internas.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("API Gateway: enrutamiento, cabeceras y documentación unificada")
class GatewayRutasTest {

    private static final Map<String, HttpServer> SERVICIOS = new ConcurrentHashMap<>();
    private static final AtomicInteger PETICIONES = new AtomicInteger();

    static {
        for (String nombre : List.of("usuarios", "clinica", "comercial", "fidelizacion")) {
            SERVICIOS.put(nombre, iniciar("ms-" + nombre));
        }
    }

    @Autowired private WebTestClient web;

    /** Servidor que responde con su nombre, la ruta recibida y algunas cabeceras. */
    private static HttpServer iniciar(String nombre) {
        try {
            HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            s.createContext("/", ex -> {
                PETICIONES.incrementAndGet();
                HttpHeaders h = new HttpHeaders();
                ex.getRequestHeaders().forEach(h::addAll);
                String json = String.format("{\"servicio\":\"%s\",\"ruta\":\"%s\",\"autorizacion\":\"%s\",\"host\":\"%s\",\"correlacion\":\"%s\"}",
                        nombre, ex.getRequestURI().getPath(), h.getFirst("Authorization"), h.getFirst("X-Forwarded-Host"),
                        h.getFirst("X-Correlation-Id"));
                byte[] cuerpo = json.getBytes(StandardCharsets.UTF_8);
                ex.getResponseHeaders().add("Content-Type", "application/json");
                ex.sendResponseHeaders(200, cuerpo.length);
                try (OutputStream os = ex.getResponseBody()) {
                    os.write(cuerpo);
                }
            });
            s.start();
            return s;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void urls(DynamicPropertyRegistry r) {
        SERVICIOS.forEach((nombre, s) -> r.add("petsalud.servicios." + nombre + "-url",
                () -> "http://127.0.0.1:" + s.getAddress().getPort()));
    }

    @AfterAll
    static void detener() {
        SERVICIOS.values().forEach(s -> s.stop(0));
    }

    @BeforeEach
    void reiniciar() {
        PETICIONES.set(0);
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "/api, ms-usuarios",
            "/api/auth/login, ms-usuarios",
            "/api/mascotas/1, ms-usuarios",
            "/api/privacidad/mis-datos, ms-usuarios",
            "/api/citas/1, ms-clinica",
            "/api/veterinarios/2/disponibilidad, ms-clinica",
            "/api/expedientes/mascota/1, ms-clinica",
            "/api/reportes/servicios-mas-solicitados, ms-clinica",
            "/api/reportes/productos-mas-vendidos, ms-comercial",
            "/api/productos, ms-comercial",
            "/api/inventario/alertas, ms-comercial",
            "/api/ventas/cliente/5, ms-comercial",
            "/api/recompensas/usuario/5/saldo, ms-fidelizacion",
            "/api/notificaciones/campanias, ms-fidelizacion"
    })
    @DisplayName("Cada ruta pública llega al microservicio que la atiende, sin cambiar la ruta")
    void enrutamiento(String ruta, String servicio) {
        web.get().uri(ruta).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.servicio").isEqualTo(servicio).jsonPath("$.ruta").isEqualTo(ruta);
    }

    @Test
    @DisplayName("Las rutas internas entre servicios no se publican (404) y no llegan a ningún microservicio")
    void rutasInternas() {
        web.get().uri("/api/internal/usuarios/1").exchange().expectStatus().isNotFound();
        web.post().uri("/api/internal/puntos").contentType(MediaType.APPLICATION_JSON).bodyValue("{}").exchange().expectStatus().isNotFound();
        web.get().uri("/no-existe").exchange().expectStatus().isNotFound();
        assertThat(PETICIONES.get()).isZero();
    }

    @Test
    @DisplayName("Propaga el token, informa el host del gateway (enlaces HATEOAS) y agrega un id de correlación")
    void cabeceras() {
        web.get().uri("/api/citas").header("Authorization", "Bearer abc.def.ghi").exchange()
                .expectStatus().isOk()
                .expectHeader().value("X-Correlation-Id", matchesPattern("[0-9a-f-]{36}"))
                .expectBody()
                .jsonPath("$.autorizacion").isEqualTo("Bearer abc.def.ghi")
                .jsonPath("$.host").value(h -> assertThat((String) h).startsWith("localhost:"))
                .jsonPath("$.correlacion").value(c -> assertThat((String) c).hasSize(36));
        web.get().uri("/api/productos").header("X-Correlation-Id", "demo-123").exchange()
                .expectHeader().valueEquals("X-Correlation-Id", "demo-123")
                .expectBody().jsonPath("$.correlacion").isEqualTo("demo-123");
    }

    @Test
    @SuppressWarnings("unchecked")
    @DisplayName("Swagger UI unificado: lista los 4 contratos y cada uno se obtiene del servicio correspondiente")
    void documentacion() {
        web.get().uri("/v3/api-docs/swagger-config").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.urls[*].url").value(urls -> assertThat((List<String>) urls).containsExactlyInAnyOrder("/docs/usuarios/v3/api-docs",
                        "/docs/clinica/v3/api-docs", "/docs/comercial/v3/api-docs", "/docs/fidelizacion/v3/api-docs"));
        web.get().uri("/docs/clinica/v3/api-docs").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.servicio").isEqualTo("ms-clinica").jsonPath("$.ruta").isEqualTo("/v3/api-docs");
        web.get().uri("/docs/fidelizacion/v3/api-docs").exchange()
                .expectBody().jsonPath("$.servicio").isEqualTo("ms-fidelizacion");
        web.get().uri("/swagger-ui.html").exchange().expectStatus().is3xxRedirection();
        web.get().uri("/actuator/health").exchange().expectStatus().isOk();
    }
}
