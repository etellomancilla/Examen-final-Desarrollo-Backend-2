package com.petsalud.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Registro público de clientes. El consentimiento explícito es obligatorio (Ley de Protección de Datos Personales). */
@Schema(description = "Datos para registrarse como cliente")
public record RegistroRequest(
        @Schema(example = "ana.rojas@mail.cl", requiredMode = Schema.RequiredMode.REQUIRED) String email,
        @Schema(description = "Mínimo 8 caracteres", example = "ClaveSegura2026", requiredMode = Schema.RequiredMode.REQUIRED) String password,
        @Schema(example = "Ana") String nombre,
        @Schema(example = "Rojas") String apellido,
        @Schema(example = "+56912345678") String telefono,
        @Schema(example = "Av. Providencia 1234, Santiago") String direccion,
        @Schema(description = "Debe ser true: acepta la política de tratamiento de sus datos personales", example = "true",
                requiredMode = Schema.RequiredMode.REQUIRED) Boolean aceptaPoliticaPrivacidad,
        @Schema(description = "Acepta recibir promociones y campañas", example = "true") Boolean recibirPromociones) {
}
