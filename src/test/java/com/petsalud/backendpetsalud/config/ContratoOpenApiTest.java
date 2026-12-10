package com.petsalud.backendpetsalud.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Valida el contrato OpenAPI que genera springdoc a partir de las anotaciones de los controladores.
 * Si alguien agrega un endpoint sin @Operation o sin respuestas documentadas, esta prueba falla.
 * Además exporta el JSON a target/openapi/petsalud-openapi.json (entregable para importar en Postman).
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("Contrato OpenAPI (/v3/api-docs) y Swagger UI")
class ContratoOpenApiTest {

    private static final Set<String> METODOS = Set.of("get", "post", "put", "delete", "patch");
    private static final Set<String> PUBLICAS = Set.of("POST /api/auth/login", "POST /api/usuarios/registro", "GET /api");

    @Autowired private MockMvc mockMvc;
    private final ObjectMapper mapper = new ObjectMapper();
    private JsonNode contrato;

    record Operacion(String clave, JsonNode nodo) {
    }

    @BeforeAll
    void descargarContrato() throws Exception {
        String json = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        contrato = mapper.readTree(json);
        Path destino = Path.of("target", "openapi", "petsalud-openapi.json");
        Files.createDirectories(destino.getParent());
        Files.writeString(destino, mapper.writerWithDefaultPrettyPrinter().writeValueAsString(contrato));
    }

    private List<Operacion> operaciones() {
        List<Operacion> lista = new ArrayList<>();
        Iterator<Map.Entry<String, JsonNode>> rutas = contrato.get("paths").fields();
        while (rutas.hasNext()) {
            Map.Entry<String, JsonNode> ruta = rutas.next();
            ruta.getValue().fields().forEachRemaining(metodo -> {
                if (METODOS.contains(metodo.getKey())) {
                    lista.add(new Operacion(metodo.getKey().toUpperCase() + " " + ruta.getKey(), metodo.getValue()));
                }
            });
        }
        return lista;
    }

    @Test
    @DisplayName("Es un documento OpenAPI 3 con título, versión y esquema de seguridad JWT")
    void cabecera() {
        assertThat(contrato.get("openapi").asText()).startsWith("3.");
        assertThat(contrato.at("/info/title").asText()).isEqualTo("API Clínica Veterinaria PetSalud");
        assertThat(contrato.at("/info/version").asText()).isEqualTo("1.0.0");
        assertThat(contrato.at("/components/securitySchemes/bearerAuth/scheme").asText()).isEqualTo("bearer");
        assertThat(contrato.at("/components/securitySchemes/bearerAuth/bearerFormat").asText()).isEqualTo("JWT");
        assertThat(contrato.at("/security/0/bearerAuth").isArray()).isTrue();
    }

    @Test
    @DisplayName("Incluye las rutas pedidas en la actividad y un tag por cada entidad principal")
    void rutasRequeridas() {
        List<String> claves = operaciones().stream().map(Operacion::clave).toList();
        assertThat(claves).contains("GET /api/citas", "GET /api/citas/{id}", "POST /api/citas",
                "GET /api/ventas", "GET /api/expedientes", "GET /api/mascotas", "GET /api/productos",
                "GET /api/recompensas", "POST /api/recompensas/usuario/{usuarioId}/canje");
        List<String> tags = new ArrayList<>();
        operaciones().forEach(op -> op.nodo().get("tags").forEach(t -> tags.add(t.asText())));
        assertThat(tags).contains("Mascotas", "Citas", "Expedientes médicos", "Productos", "Ventas", "Recompensas");
    }

    @Test
    @DisplayName("El 100 % de las operaciones tiene resumen, tag y al menos una respuesta 2xx documentada")
    void todasDocumentadas() {
        List<Operacion> ops = operaciones();
        assertThat(ops).hasSizeGreaterThanOrEqualTo(50);
        for (Operacion op : ops) {
            assertThat(op.nodo().path("summary").asText()).as("summary de %s", op.clave()).isNotBlank();
            assertThat(op.nodo().path("tags").size()).as("tag de %s", op.clave()).isPositive();
            List<String> codigos = new ArrayList<>();
            op.nodo().get("responses").fieldNames().forEachRemaining(codigos::add);
            assertThat(codigos).as("respuesta 2xx de %s", op.clave()).anyMatch(c -> c.startsWith("2"));
        }
    }

    @Test
    @DisplayName("Cada operación tiene un operationId único y legible (sin sufijos _1, _2 generados por colisión)")
    void operationIdsUnicos() {
        List<String> ids = operaciones().stream().map(op -> op.nodo().path("operationId").asText()).toList();
        assertThat(ids).doesNotHaveDuplicates().allSatisfy(id -> assertThat(id).isNotBlank().doesNotMatch(".*_\\d+$"));
        assertThat(ids).contains("listarCitas", "obtenerCitaPorId", "agendarCita", "listarTodasLasVentas", "listarTodos");
    }

    @Test
    @DisplayName("Las operaciones protegidas documentan 401 y 403; las públicas no exigen token")
    void seguridadDocumentada() {
        for (Operacion op : operaciones()) {
            JsonNode respuestas = op.nodo().get("responses");
            if (PUBLICAS.contains(op.clave())) {
                assertThat(op.nodo().get("security")).as("%s debe ser pública", op.clave()).isNotNull();
                assertThat(op.nodo().get("security").size()).isZero();
            } else {
                assertThat(op.nodo().get("security")).as("%s hereda la seguridad global", op.clave()).isNull();
                assertThat(respuestas.has("401")).as("401 en %s", op.clave()).isTrue();
                assertThat(respuestas.has("403")).as("403 en %s", op.clave()).isTrue();
            }
        }
    }

    @Test
    @DisplayName("Todas las respuestas de error usan ErrorResponse con un ejemplo que corresponde a su código")
    void erroresConEsquema() {
        for (Operacion op : operaciones()) {
            op.nodo().get("responses").fields().forEachRemaining(r -> {
                if (r.getKey().startsWith("4")) {
                    assertThat(r.getValue().at("/content/application~1json/schema/$ref").asText())
                            .as("esquema del %s en %s", r.getKey(), op.clave())
                            .isEqualTo("#/components/schemas/ErrorResponse");
                    // el ejemplo debe corresponder al código (antes los 401/403 mostraban un 404)
                    assertThat(r.getValue().at("/content/application~1json/example/status").asInt())
                            .as("ejemplo del %s en %s", r.getKey(), op.clave())
                            .isEqualTo(Integer.parseInt(r.getKey()));
                }
            });
        }
        assertThat(contrato.at("/components/schemas/ErrorResponse/properties").has("mensaje")).isTrue();
    }

    @Test
    @DisplayName("Las respuestas HAL declaran application/hal+json y su esquema incluye _links")
    void respuestasHal() {
        JsonNode citaPorId = contrato.at("/paths/~1api~1citas~1{id}/get/responses/200/content/application~1hal+json");
        assertThat(citaPorId.at("/schema/$ref").asText()).isEqualTo("#/components/schemas/EntityModelCita");
        assertThat(citaPorId.at("/examples").size()).isPositive();
        assertThat(contrato.at("/components/schemas/EntityModelCita/properties").has("_links")).isTrue();
        assertThat(contrato.at("/components/schemas/CollectionModelEntityModelCita/properties").has("_embedded")).isTrue();
        // El login no es un recurso HAL: se documenta como JSON simple
        assertThat(contrato.at("/paths/~1api~1auth~1login/post/responses/200/content").has("application/json")).isTrue();
    }

    @Test
    @DisplayName("Los endpoints principales (Cita, Venta, Expediente) traen ejemplos de respuesta con enlaces")
    void ejemplosPrincipales() {
        for (String puntero : List.of(
                "/paths/~1api~1citas/post/responses/201/content/application~1hal+json/examples",
                "/paths/~1api~1ventas~1{id}/get/responses/200/content/application~1hal+json/examples",
                "/paths/~1api~1expedientes/post/responses/201/content/application~1hal+json/examples")) {
            JsonNode ejemplos = contrato.at(puntero);
            assertThat(ejemplos.size()).as(puntero).isPositive();
            assertThat(ejemplos.toString()).contains("_links");
        }
        assertThat(contrato.at("/components/schemas/CitaRequest/properties/fechaHora/example").asText())
                .isEqualTo("2026-12-20T10:30:00");
    }

    @Test
    @DisplayName("Swagger UI está disponible sin autenticación en /swagger-ui.html")
    void swaggerUi() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
