package com.petsalud.common.openapi;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("OpenApiComun - contrato común de los microservicios")
class OpenApiComunTest {

    private final OpenApiComun config = new OpenApiComun();

    @Test
    @DisplayName("Define título, servidor del gateway y el esquema bearerAuth global")
    void cabecera() {
        OpenAPI api = config.petSaludOpenApi("ms-x", "desc", "http://localhost:8080");
        assertThat(api.getInfo().getTitle()).isEqualTo("ms-x");
        assertThat(api.getServers().get(0).getUrl()).isEqualTo("http://localhost:8080");
        assertThat(api.getComponents().getSecuritySchemes().get("bearerAuth").getBearerFormat()).isEqualTo("JWT");
        assertThat(api.getSecurity().get(0)).containsKey("bearerAuth");
        OpenAPI vacio = new OpenAPI().components(new Components());
        config.esquemaDeErrores().customise(vacio);
        assertThat(vacio.getComponents().getSchemas()).containsKey("ErrorResponse");
    }

    @Test
    @DisplayName("Operación protegida: agrega 401/403 y un ejemplo de error por código")
    void protegida() {
        Operation op = new Operation().responses(new ApiResponses()
                .addApiResponse("200", new ApiResponse().description("ok"))
                .addApiResponse("404", new ApiResponse().description("No existe")));
        config.respuestasDeErrorComunes().customize(op, null);
        assertThat(op.getResponses()).containsKeys("401", "403");
        assertThat(op.getResponses().get("404").getContent().get("application/json").getExample())
                .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.MAP).containsEntry("status", 404).containsEntry("mensaje", "No existe");
        assertThat(op.getResponses().get("200").getContent()).isNull();
    }

    @Test
    @DisplayName("Operación pública (security vacío): no agrega 401/403")
    void publica() {
        Operation op = new Operation().security(List.of()).responses(new ApiResponses().addApiResponse("200", new ApiResponse()));
        config.respuestasDeErrorComunes().customize(op, null);
        assertThat(op.getResponses()).doesNotContainKeys("401", "403");
        assertThat(OpenApiComun.ejemploDeError("599", "x")).containsEntry("error", "Error");
    }
}
