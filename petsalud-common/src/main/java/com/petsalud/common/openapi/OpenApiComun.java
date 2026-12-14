package com.petsalud.common.openapi;

import com.petsalud.common.web.ErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Configuración OpenAPI común a todos los microservicios:
 * - Datos de la API (título y descripción propios de cada servicio, por propiedades).
 * - Servidor = API Gateway, para que "Try it out" de Swagger pase por el punto único de entrada.
 * - Esquema de seguridad bearerAuth (JWT) aplicado a todas las operaciones salvo las marcadas como públicas.
 * - Respuestas 401/403 en toda operación protegida y ErrorResponse con un ejemplo propio en cada código de error.
 */
@Configuration
public class OpenApiComun {

    public static final String SEGURIDAD_JWT = "bearerAuth";

    @Bean
    public OpenAPI petSaludOpenApi(@Value("${petsalud.openapi.titulo:API PetSalud}") String titulo,
                                   @Value("${petsalud.openapi.descripcion:}") String descripcion,
                                   @Value("${petsalud.gateway-url:http://localhost:8080}") String gatewayUrl) {
        return new OpenAPI()
                .info(new Info().title(titulo).version("1.0.0").description(descripcion)
                        .contact(new Contact().name("Equipo PetSalud: Enrique Tello y Felipe Bustamante")))
                .servers(List.of(new Server().url(gatewayUrl).description("API Gateway (punto único de entrada)")))
                .components(new Components().addSecuritySchemes(SEGURIDAD_JWT, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                        .description("Token obtenido en POST /api/auth/login. En Swagger: Authorize y pegar solo el token.")))
                .addSecurityItem(new SecurityRequirement().addList(SEGURIDAD_JWT));
    }

    @Bean
    public OpenApiCustomizer esquemaDeErrores() {
        return openApi -> ModelConverters.getInstance().read(ErrorResponse.class)
                .forEach((nombre, esquema) -> openApi.getComponents().addSchemas(nombre, esquema));
    }

    @Bean
    public OperationCustomizer respuestasDeErrorComunes() {
        return (operation, handlerMethod) -> {
            boolean publica = operation.getSecurity() != null && operation.getSecurity().isEmpty();
            if (!publica) {
                operation.getResponses().putIfAbsent("401", new ApiResponse().description("No autenticado: falta el token, es inválido o expiró"));
                operation.getResponses().putIfAbsent("403", new ApiResponse().description("Sin permiso: el rol del usuario no puede usar este recurso"));
            }
            operation.getResponses().forEach((codigo, respuesta) -> {
                if (codigo.startsWith("4") || codigo.startsWith("5")) {
                    respuesta.setContent(new Content().addMediaType("application/json", new MediaType()
                            .schema(new Schema<>().$ref("#/components/schemas/ErrorResponse"))
                            .example(ejemploDeError(codigo, respuesta.getDescription()))));
                }
            });
            return operation;
        };
    }

    static Map<String, Object> ejemploDeError(String codigo, String descripcion) {
        int status = Integer.parseInt(codigo);
        HttpStatus httpStatus = HttpStatus.resolve(status);
        Map<String, Object> ejemplo = new LinkedHashMap<>();
        ejemplo.put("timestamp", "2026-12-20T10:31:02.123");
        ejemplo.put("status", status);
        ejemplo.put("error", httpStatus != null ? httpStatus.getReasonPhrase() : "Error");
        ejemplo.put("mensaje", descripcion);
        return ejemplo;
    }
}
