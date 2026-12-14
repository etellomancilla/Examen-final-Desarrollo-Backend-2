package com.petsalud.clinica.service;

import com.petsalud.clinica.Datos;
import com.petsalud.clinica.cliente.FidelizacionCliente;
import com.petsalud.clinica.dto.ResumenRecordatorios;
import com.petsalud.clinica.entity.Cita;
import com.petsalud.clinica.entity.EstadoCita;
import com.petsalud.clinica.entity.ExpedienteMedico;
import com.petsalud.clinica.repository.CitaRepository;
import com.petsalud.clinica.repository.ExpedienteMedicoRepository;
import com.petsalud.common.web.ServicioNoDisponibleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RecordatorioService - recordatorios automáticos de citas, vacunas y controles")
class RecordatorioServiceTest {

    @Mock private CitaRepository citas;
    @Mock private ExpedienteMedicoRepository expedientes;
    @Mock private FidelizacionCliente fidelizacion;
    @Mock private CitaService citaService;
    private RecordatorioService service;

    @BeforeEach
    void preparar() {
        service = new RecordatorioService(citas, expedientes, fidelizacion, citaService, Datos.reloj());
    }

    @Test
    @DisplayName("Avisa citas de las próximas 24 h y vacunas de los próximos 7 días, y marca lo enviado para no repetir")
    void envia() {
        Cita manana = Datos.cita(1L, EstadoCita.AGENDADA);
        ExpedienteMedico vacuna = Datos.vacuna(4L);
        when(citas.findByEstadoAndRecordatorioEnviadoFalseAndFechaHoraBetween(EstadoCita.AGENDADA, Datos.AHORA, Datos.AHORA.plusHours(24)))
                .thenReturn(List.of(manana));
        when(expedientes.findByRecordatorioEnviadoFalseAndProximoControlBetween(Datos.AHORA.toLocalDate(), Datos.AHORA.toLocalDate().plusDays(7)))
                .thenReturn(List.of(vacuna));
        when(citas.findByEstadoAndPuntosAcreditadosFalse(EstadoCita.COMPLETADA)).thenReturn(List.of());

        ResumenRecordatorios r = service.ejecutar();

        assertThat(r.citasRecordadas()).isEqualTo(1);
        assertThat(r.controlesRecordados()).isEqualTo(1);
        assertThat(manana.isRecordatorioEnviado()).isTrue();
        assertThat(vacuna.isRecordatorioEnviado()).isTrue();
        verify(fidelizacion).notificar(eq(5L), eq("RECORDATORIO_CITA"), anyString(), eq("Tienes una cita de consulta general el 15-12-2026 10:00"));
        verify(fidelizacion).notificar(eq(5L), eq("RECORDATORIO_SALUD"), eq("Se acerca la próxima vacuna"),
                eq("Corresponde la próxima vacuna (Antirrábica) el 15-12-2027"));
    }

    @Test
    @DisplayName("Si ms-fidelizacion no responde, el recordatorio queda pendiente para la próxima ejecución")
    void fidelizacionCaida() {
        Cita manana = Datos.cita(1L, EstadoCita.AGENDADA);
        when(citas.findByEstadoAndRecordatorioEnviadoFalseAndFechaHoraBetween(any(), any(), any())).thenReturn(List.of(manana));
        when(expedientes.findByRecordatorioEnviadoFalseAndProximoControlBetween(any(), any())).thenReturn(List.of());
        when(citas.findByEstadoAndPuntosAcreditadosFalse(EstadoCita.COMPLETADA)).thenReturn(List.of());
        doThrow(new ServicioNoDisponibleException("caído", null)).when(fidelizacion).notificar(any(), any(), any(), any());

        assertThat(service.ejecutar().citasRecordadas()).isZero();
        assertThat(manana.isRecordatorioEnviado()).isFalse();
        verify(citas, never()).save(any());
    }

    @Test
    @DisplayName("Reintenta los puntos pendientes de citas completadas; la ejecución programada usa el mismo proceso")
    void reintentaPuntos() {
        Cita ok = Datos.cita(1L, EstadoCita.COMPLETADA);
        Cita sigueFallando = Datos.cita(2L, EstadoCita.COMPLETADA);
        when(citas.findByEstadoAndRecordatorioEnviadoFalseAndFechaHoraBetween(any(), any(), any())).thenReturn(List.of());
        when(expedientes.findByRecordatorioEnviadoFalseAndProximoControlBetween(any(), any())).thenReturn(List.of());
        when(citas.findByEstadoAndPuntosAcreditadosFalse(EstadoCita.COMPLETADA)).thenReturn(List.of(ok, sigueFallando));
        when(citaService.acreditarPuntos(ok)).thenReturn(true);
        when(citaService.acreditarPuntos(sigueFallando)).thenReturn(false);

        service.ejecutarProgramado();

        verify(citas).save(ok);
        verify(citas, never()).save(sigueFallando);
    }
}
