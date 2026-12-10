package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Credenciales enviadas a POST /api/auth/login. */
@Schema(description = "Credenciales de acceso")
public record LoginRequest(
        @Schema(description = "Email registrado", example = "admin@petsalud.cl", requiredMode = Schema.RequiredMode.REQUIRED) String email,
        @Schema(description = "Contraseña", example = "AdminPetSalud2026", requiredMode = Schema.RequiredMode.REQUIRED) String password) {
}
