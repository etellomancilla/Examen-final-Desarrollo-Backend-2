package com.petsalud.usuarios.dto;

import com.petsalud.usuarios.entity.Mascota;
import com.petsalud.usuarios.entity.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

/** Derecho de acceso y portabilidad: todos los datos personales que la clínica guarda del titular. */
@Schema(description = "Datos personales del titular (derecho de acceso y portabilidad)")
public record MisDatosResponse(Usuario usuario, List<Mascota> mascotas, LocalDateTime fechaConsentimiento,
                               LocalDateTime fechaExportacion, String nota) {
}
