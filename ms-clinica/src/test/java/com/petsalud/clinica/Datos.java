package com.petsalud.clinica;

import com.petsalud.clinica.dto.MascotaResumen;
import com.petsalud.clinica.dto.UsuarioResumen;
import com.petsalud.clinica.entity.*;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Datos de prueba compartidos. El reloj queda fijo el lunes 14-12-2026 a las 08:00. */
public final class Datos {

    public static final ZoneId ZONA = ZoneId.of("America/Santiago");
    public static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 14, 8, 0);
    public static final LocalDate MARTES = LocalDate.of(2026, 12, 15);
    public static final LocalDate DOMINGO = LocalDate.of(2026, 12, 20);

    private Datos() {
    }

    public static Clock reloj() {
        return Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
    }

    public static MascotaResumen firulais() {
        return new MascotaResumen(1L, "Firulais", "Perro", 5L);
    }

    public static UsuarioResumen veterinario() {
        return new UsuarioResumen(2L, "vet@petsalud.cl", "Camila", "Rojas", "VETERINARIO", true, false);
    }

    public static Cita cita(Long id, EstadoCita estado) {
        return Cita.builder().id(id).mascotaId(1L).clienteId(5L).veterinarioId(2L).sucursalId(1L)
                .fechaHora(MARTES.atTime(10, 0)).tipoServicio(TipoServicio.CONSULTA_GENERAL).motivo("Control").estado(estado).build();
    }

    public static ExpedienteMedico vacuna(Long id) {
        return ExpedienteMedico.builder().id(id).mascotaId(1L).clienteId(5L).veterinarioId(2L).citaId(1L)
                .tipo(TipoRegistroClinico.VACUNACION).fecha(AHORA).descripcion("Antirrábica").proximoControl(MARTES.plusYears(1)).build();
    }
}
