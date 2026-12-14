package com.petsalud.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Token de acceso emitido tras un login correcto")
public record LoginResponse(
        @Schema(description = "Token JWT firmado con HS256", example = "eyJhbGciOiJIUzI1NiJ9.eyJpc3MiOiJwZXRzYWx1ZC1iYWNrZW5kIn0.firma") String token,
        @Schema(description = "Tipo de token", example = "Bearer") String tipo,
        @Schema(description = "Segundos de vigencia", example = "3600") long expiraEnSegundos,
        @Schema(description = "Id del usuario", example = "1") Long usuarioId,
        @Schema(description = "Email", example = "admin@petsalud.cl") String email,
        @Schema(description = "Rol", example = "ADMIN") String rol) {
}
