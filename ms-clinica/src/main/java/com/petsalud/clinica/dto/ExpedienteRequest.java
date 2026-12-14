package com.petsalud.clinica.dto;

import com.petsalud.clinica.entity.ExpedienteMedico;
import com.petsalud.clinica.entity.TipoRegistroClinico;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Registro a agregar al historial médico. Lo firma el veterinario autenticado")
public record ExpedienteRequest(
        @Schema(example = "1", requiredMode = Schema.RequiredMode.REQUIRED) Long mascotaId,
        @Schema(example = "VACUNACION", requiredMode = Schema.RequiredMode.REQUIRED) TipoRegistroClinico tipo,
        @Schema(example = "Vacuna antirrábica anual, lote AR-2291", requiredMode = Schema.RequiredMode.REQUIRED) String descripcion,
        @Schema(description = "Obligatorio en CONSULTA, CONTROL y CIRUGIA", example = "Paciente sano") String diagnostico,
        @Schema(description = "Obligatorio en CONSULTA, CONTROL y CIRUGIA", example = "Reposo 24 horas") String tratamiento,
        @Schema(description = "Obligatorio en LABORATORIO", example = "Hemograma normal") String resultadoLaboratorio,
        @Schema(description = "Obligatoria en VACUNACION y DESPARASITACION", example = "2027-12-21") LocalDate proximoControl,
        @Schema(example = "1") Long citaId) {

    public ExpedienteMedico aEntidad() {
        return ExpedienteMedico.builder().mascotaId(mascotaId).tipo(tipo).descripcion(descripcion).diagnostico(diagnostico)
                .tratamiento(tratamiento).resultadoLaboratorio(resultadoLaboratorio).proximoControl(proximoControl).citaId(citaId).build();
    }
}
