package com.petsalud.clinica.service;

import com.petsalud.clinica.cliente.FidelizacionCliente;
import com.petsalud.clinica.dto.ResumenRecordatorios;
import com.petsalud.clinica.entity.Cita;
import com.petsalud.clinica.entity.EstadoCita;
import com.petsalud.clinica.entity.ExpedienteMedico;
import com.petsalud.clinica.repository.CitaRepository;
import com.petsalud.clinica.repository.ExpedienteMedicoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Recordatorios automáticos (requisito del caso): todos los días a las 09:00
 * - avisa de las citas de las próximas 24 horas,
 * - avisa de vacunas, desparasitaciones y controles que vencen en los próximos 7 días,
 * - reintenta acreditar los puntos de citas completadas que quedaron pendientes.
 */
@Service
public class RecordatorioService {

    private static final Logger log = LoggerFactory.getLogger(RecordatorioService.class);
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final CitaRepository citas;
    private final ExpedienteMedicoRepository expedientes;
    private final FidelizacionCliente fidelizacion;
    private final CitaService citaService;
    private final Clock reloj;

    public RecordatorioService(CitaRepository citas, ExpedienteMedicoRepository expedientes, FidelizacionCliente fidelizacion,
                               CitaService citaService, Clock reloj) {
        this.citas = citas;
        this.expedientes = expedientes;
        this.fidelizacion = fidelizacion;
        this.citaService = citaService;
        this.reloj = reloj;
    }

    @Scheduled(cron = "${petsalud.recordatorios.cron:0 0 9 * * *}")
    public void ejecutarProgramado() {
        ResumenRecordatorios r = ejecutar();
        log.info("Recordatorios enviados: {} citas, {} controles; puntos reintentados: {}",
                r.citasRecordadas(), r.controlesRecordados(), r.puntosReintentados());
    }

    @Transactional
    public ResumenRecordatorios ejecutar() {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        int citasRecordadas = 0;
        for (Cita c : citas.findByEstadoAndRecordatorioEnviadoFalseAndFechaHoraBetween(EstadoCita.AGENDADA, ahora, ahora.plusHours(24))) {
            if (enviar(c.getClienteId(), "RECORDATORIO_CITA", "Recordatorio de cita",
                    "Tienes una cita de " + c.getTipoServicio().getNombre().toLowerCase() + " el " + c.getFechaHora().format(FORMATO))) {
                c.setRecordatorioEnviado(true);
                citas.save(c);
                citasRecordadas++;
            }
        }
        int controles = 0;
        LocalDate hoy = ahora.toLocalDate();
        for (ExpedienteMedico e : expedientes.findByRecordatorioEnviadoFalseAndProximoControlBetween(hoy, hoy.plusDays(7))) {
            if (enviar(e.getClienteId(), "RECORDATORIO_SALUD", "Se acerca la próxima " + e.getTipo().getNombre(),
                    "Corresponde la próxima " + e.getTipo().getNombre() + " (" + e.getDescripcion() + ") el " + e.getProximoControl().format(DIA))) {
                e.setRecordatorioEnviado(true);
                expedientes.save(e);
                controles++;
            }
        }
        int reintentos = 0;
        for (Cita c : citas.findByEstadoAndPuntosAcreditadosFalse(EstadoCita.COMPLETADA)) {
            if (citaService.acreditarPuntos(c)) {
                citas.save(c);
                reintentos++;
            }
        }
        return new ResumenRecordatorios(citasRecordadas, controles, reintentos);
    }

    private boolean enviar(Long usuarioId, String tipo, String titulo, String mensaje) {
        try {
            fidelizacion.notificar(usuarioId, tipo, titulo, mensaje);
            return true;
        } catch (RuntimeException e) {
            log.warn("No se pudo enviar el recordatorio a {}: {}", usuarioId, e.getMessage());
            return false;
        }
    }
}
