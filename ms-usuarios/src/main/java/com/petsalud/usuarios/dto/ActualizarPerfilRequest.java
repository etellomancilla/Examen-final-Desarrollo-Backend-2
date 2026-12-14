package com.petsalud.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Derecho de rectificación y oposición: datos de contacto y preferencia de promociones. */
@Schema(description = "Datos de contacto que el titular puede corregir")
public record ActualizarPerfilRequest(
        @Schema(example = "Ana") String nombre,
        @Schema(example = "Rojas") String apellido,
        @Schema(example = "+56987654321") String telefono,
        @Schema(example = "Los Leones 456, Providencia") String direccion,
        @Schema(description = "false = se opone a recibir promociones", example = "false") Boolean recibirPromociones) {
}
