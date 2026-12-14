package com.petsalud.clinica.datos;

import com.petsalud.clinica.entity.*;
import com.petsalud.clinica.repository.CitaRepository;
import com.petsalud.clinica.repository.ExpedienteMedicoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Datos de demostración (ids de ms-usuarios: veterinario 2, clientes 5 y 6, mascotas 1, 2 y 3).
 * La cita completada queda con los puntos pendientes para mostrar el reintento automático.
 */
@Component
@ConditionalOnProperty(name = "petsalud.demo.datos", havingValue = "true")
public class DatosDemo implements CommandLineRunner {

    private final CitaRepository citas;
    private final ExpedienteMedicoRepository expedientes;
    private final Clock reloj;

    public DatosDemo(CitaRepository citas, ExpedienteMedicoRepository expedientes, Clock reloj) {
        this.citas = citas;
        this.expedientes = expedientes;
        this.reloj = reloj;
    }

    @Override
    public void run(String... args) {
        if (citas.count() > 0) {
            return;
        }
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate habil = hoy.plusDays(1);
        while (habil.getDayOfWeek() == DayOfWeek.SUNDAY) {
            habil = habil.plusDays(1);
        }
        LocalDateTime haceUnaSemana = hoy.minusDays(7).atTime(11, 0);

        Cita pasada = citas.save(Cita.builder().mascotaId(1L).clienteId(5L).veterinarioId(2L).sucursalId(1L)
                .fechaHora(haceUnaSemana).tipoServicio(TipoServicio.VACUNACION).motivo("Vacuna antirrábica anual")
                .estado(EstadoCita.COMPLETADA).puntosAcreditados(false).build());
        citas.save(Cita.builder().mascotaId(1L).clienteId(5L).veterinarioId(2L).sucursalId(1L)
                .fechaHora(habil.atTime(10, 0)).tipoServicio(TipoServicio.CONTROL).motivo("Control post vacuna").build());
        citas.save(Cita.builder().mascotaId(2L).clienteId(5L).veterinarioId(2L).sucursalId(2L)
                .fechaHora(habil.atTime(15, 0)).tipoServicio(TipoServicio.PELUQUERIA).motivo("Corte y baño").build());
        citas.save(Cita.builder().mascotaId(3L).clienteId(6L).veterinarioId(2L).sucursalId(4L)
                .fechaHora(habil.plusDays(2).atTime(9, 30)).tipoServicio(TipoServicio.CONSULTA_GENERAL).motivo("Decaimiento y poco apetito").build());

        expedientes.save(ExpedienteMedico.builder().mascotaId(1L).clienteId(5L).veterinarioId(2L).citaId(pasada.getId())
                .tipo(TipoRegistroClinico.VACUNACION).fecha(haceUnaSemana.plusMinutes(20))
                .descripcion("Vacuna antirrábica anual, lote AR-2291").proximoControl(hoy.plusDays(5)).build());
        expedientes.save(ExpedienteMedico.builder().mascotaId(1L).clienteId(5L).veterinarioId(2L)
                .tipo(TipoRegistroClinico.CONSULTA).fecha(hoy.minusMonths(2).atTime(12, 0))
                .descripcion("Cojera leve pata trasera derecha").diagnostico("Esguince leve").tratamiento("Antiinflamatorio 5 días y reposo").build());
        expedientes.save(ExpedienteMedico.builder().mascotaId(2L).clienteId(5L).veterinarioId(2L)
                .tipo(TipoRegistroClinico.LABORATORIO).fecha(hoy.minusMonths(1).atTime(16, 0))
                .descripcion("Perfil bioquímico").resultadoLaboratorio("Valores renales dentro de rango").build());
        expedientes.save(ExpedienteMedico.builder().mascotaId(3L).clienteId(6L).veterinarioId(2L)
                .tipo(TipoRegistroClinico.DESPARASITACION).fecha(hoy.minusMonths(3).atTime(10, 0))
                .descripcion("Desparasitación interna").proximoControl(hoy.plusDays(3)).build());
    }
}
