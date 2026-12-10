package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Respuesta del login: token JWT y datos básicos de la sesión. */
@Schema(description = "Token de acceso emitido tras un login correcto")
public record LoginResponse(
        @Schema(description = "Token JWT firmado (HS256)", example = "eyJhbGciOiJIUzI1NiJ9.eyJpc3MiOiJwZXRzYWx1ZC1iYWNrZW5kIn0.firma") String token,
        @Schema(description = "Tipo de token para la cabecera Authorization", example = "Bearer") String tipo,
        @Schema(description = "Segundos de vigencia del token", example = "3600") long expiraEnSegundos,
        @Schema(description = "Email del usuario autenticado", example = "admin@petsalud.cl") String email,
        @Schema(description = "Rol del usuario", example = "ADMIN") String rol) {
}
