package com.petsalud.backendpetsalud.config;

import com.petsalud.backendpetsalud.dto.ErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Configuración general del contrato OpenAPI.
 * - Datos de la API y servidor.
 * - Esquema de seguridad "bearerAuth" (JWT) aplicado a todas las operaciones, salvo las marcadas como públicas.
 * - Respuestas de error comunes (401/403) y esquema ErrorResponse para todos los códigos de error.
 */
@Configuration
@SecurityScheme(
        name = OpenApiConfig.SEGURIDAD_JWT,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Token obtenido en POST /api/auth/login. En Swagger UI: botón Authorize y pegar solo el token.")
public class OpenApiConfig {

    public static final String SEGURIDAD_JWT = "bearerAuth";
    private static final String ESQUEMA_ERROR = "ErrorResponse";

    @Bean
    public OpenAPI petSaludOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Clínica Veterinaria PetSalud")
                        .version("1.0.0")
                        .description("""
                                API REST del backend de PetSalud: citas, expedientes médicos, mascotas, productos, \
                                ventas, recompensas y notificaciones.

                                **Autenticación:** obtener un token con `POST /api/auth/login` y enviarlo como \
                                `Authorization: Bearer <token>`.

                                **HATEOAS:** las respuestas usan formato HAL (`application/hal+json`). Cada recurso trae \
                                en `_links` las rutas relacionadas y las acciones disponibles según su estado y el rol \
                                del usuario. El punto de entrada es `GET /api`.""")
                        .contact(new Contact().name("Equipo PetSalud")))
                .servers(List.of(new Server().url("http://localhost:8080").description("Servidor local")))
                .addSecurityItem(new SecurityRequirement().addList(SEGURIDAD_JWT));
    }

    /** Registra el esquema ErrorResponse en components para poder referenciarlo desde cualquier respuesta. */
    @Bean
    public OpenApiCustomizer esquemaDeErrores() {
        return openApi -> ModelConverters.getInstance().read(ErrorResponse.class)
                .forEach((nombre, esquema) -> openApi.getComponents().addSchemas(nombre, esquema));
    }

    /**
     * Agrega 401 y 403 a toda operación protegida y asigna el esquema ErrorResponse a todas las respuestas
     * de error. Mantiene la documentación consistente en todos los endpoints.
     */
    @Bean
    public OperationCustomizer respuestasDeErrorComunes() {
        return (operation, handlerMethod) -> {
            ApiResponses respuestas = operation.getResponses();
            boolean publica = operation.getSecurity() != null && operation.getSecurity().isEmpty();
            if (!publica) {
                respuestas.putIfAbsent("401", new ApiResponse()
                        .description("No autenticado: falta el token, es inválido o expiró"));
                respuestas.putIfAbsent("403", new ApiResponse()
                        .description("Sin permiso: el rol del usuario no puede usar este recurso"));
            }
            // Un error SIEMPRE devuelve ErrorResponse en JSON: se reemplaza el contenido que springdoc infiere
            // a partir del tipo de retorno del método (que describiría el recurso, no el error)
            respuestas.forEach((codigo, respuesta) -> {
                if (codigo.startsWith("4") || codigo.startsWith("5")) {
                    respuesta.setContent(new Content().addMediaType("application/json",
                            new MediaType()
                                    .schema(new Schema<>().$ref("#/components/schemas/" + ESQUEMA_ERROR))
                                    .example(ejemploDeError(codigo, respuesta.getDescription()))));
                }
            });
            return operation;
        };
    }

    /**
     * Ejemplo propio para cada código de error. Sin esto, todas las respuestas de error mostraban el ejemplo
     * del esquema ErrorResponse (un 404), incluso en las respuestas 401 y 403.
     */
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
