package com.petsalud.common.pruebas;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Valida el contrato OpenAPI que genera springdoc a partir de las anotaciones de cada microservicio.
 * Si alguien agrega un endpoint sin documentar, o con errores sin esquema, la build falla.
 * Exporta el JSON a target/openapi/&lt;servicio&gt;-openapi.json.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class ContratoOpenApiBase {

    private static final Set<String> METODOS = Set.of("get", "post", "put", "delete", "patch");

    @Autowired protected MockMvc mockMvc;
    protected JsonNode contrato;

    protected record Operacion(String clave, JsonNode nodo) {
    }

    /** Nombre del servicio, para el archivo exportado. */
    protected abstract String servicio();

    /** Operaciones "MÉTODO /ruta" que deben existir. */
    protected abstract List<String> operacionesRequeridas();

    /** Operaciones públicas (sin token). */
    protected abstract Set<String> operacionesPublicas();

    @BeforeAll
    void descargarContrato() throws Exception {
        String json = mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        ObjectMapper mapper = new ObjectMapper();
        contrato = mapper.readTree(json);
        Path destino = Path.of("target", "openapi", servicio() + "-openapi.json");
        Files.createDirectories(destino.getParent());
        Files.writeString(destino, mapper.writerWithDefaultPrettyPrinter().writeValueAsString(contrato));
    }

    protected List<Operacion> operaciones() {
        List<Operacion> lista = new ArrayList<>();
        contrato.get("paths").fields().forEachRemaining(ruta -> ruta.getValue().fields().forEachRemaining(m -> {
            if (METODOS.contains(m.getKey())) {
                lista.add(new Operacion(m.getKey().toUpperCase() + " " + ruta.getKey(), m.getValue()));
            }
        }));
        return lista;
    }

    @Test
    @DisplayName("Documento OpenAPI 3 con esquema de seguridad JWT y servidor = API Gateway")
    void cabecera() {
        assertThat(contrato.get("openapi").asText()).startsWith("3.");
        assertThat(contrato.at("/components/securitySchemes/bearerAuth/scheme").asText()).isEqualTo("bearer");
        assertThat(contrato.at("/components/securitySchemes/bearerAuth/bearerFormat").asText()).isEqualTo("JWT");
        assertThat(contrato.at("/servers/0/url").asText()).isEqualTo("http://localhost:8080");
    }

    @Test
    @DisplayName("Incluye las operaciones requeridas y ninguna ruta interna")
    void rutasRequeridas() {
        List<String> claves = operaciones().stream().map(Operacion::clave).toList();
        assertThat(claves).containsAll(operacionesRequeridas());
        assertThat(claves).noneMatch(c -> c.contains("/api/internal"));
    }

    @Test
    @DisplayName("El 100 % de las operaciones tiene resumen, tag, operationId único y respuesta 2xx")
    void todasDocumentadas() {
        List<String> ids = new ArrayList<>();
        for (Operacion op : operaciones()) {
            assertThat(op.nodo().path("summary").asText()).as("summary de %s", op.clave()).isNotBlank();
            assertThat(op.nodo().path("tags").size()).as("tag de %s", op.clave()).isPositive();
            List<String> codigos = new ArrayList<>();
            op.nodo().get("responses").fieldNames().forEachRemaining(codigos::add);
            assertThat(codigos).as("2xx de %s", op.clave()).anyMatch(c -> c.startsWith("2"));
            ids.add(op.nodo().path("operationId").asText());
        }
        assertThat(ids).doesNotHaveDuplicates().allSatisfy(id -> assertThat(id).doesNotMatch(".*_\\d+$"));
    }

    @Test
    @DisplayName("Las operaciones protegidas documentan 401/403; las públicas no exigen token")
    void seguridadDocumentada() {
        for (Operacion op : operaciones()) {
            if (operacionesPublicas().contains(op.clave())) {
                assertThat(op.nodo().get("security")).as("%s pública", op.clave()).isNotNull();
                assertThat(op.nodo().get("security").size()).isZero();
            } else {
                assertThat(op.nodo().get("responses").has("401")).as("401 en %s", op.clave()).isTrue();
                assertThat(op.nodo().get("responses").has("403")).as("403 en %s", op.clave()).isTrue();
            }
        }
    }

    @Test
    @DisplayName("Cada error usa ErrorResponse con un ejemplo que corresponde a su código")
    void errores() {
        for (Operacion op : operaciones()) {
            op.nodo().get("responses").fields().forEachRemaining(r -> {
                if (r.getKey().startsWith("4") || r.getKey().startsWith("5")) {
                    assertThat(r.getValue().at("/content/application~1json/schema/$ref").asText())
                            .as("esquema %s en %s", r.getKey(), op.clave()).isEqualTo("#/components/schemas/ErrorResponse");
                    assertThat(r.getValue().at("/content/application~1json/example/status").asInt())
                            .as("ejemplo %s en %s", r.getKey(), op.clave()).isEqualTo(Integer.parseInt(r.getKey()));
                }
            });
        }
    }

    @Test
    @DisplayName("Swagger UI disponible sin autenticación")
    void swaggerUi() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
