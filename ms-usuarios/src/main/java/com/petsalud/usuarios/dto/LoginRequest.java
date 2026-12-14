package com.petsalud.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Credenciales de acceso")
public record LoginRequest(
        @Schema(description = "Email registrado", example = "admin@petsalud.cl", requiredMode = Schema.RequiredMode.REQUIRED) String email,
        @Schema(description = "Contraseña", example = "Admin2026!", requiredMode = Schema.RequiredMode.REQUIRED) String password) {
}
