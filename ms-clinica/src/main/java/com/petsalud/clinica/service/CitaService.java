package com.petsalud.clinica.service;

import com.petsalud.clinica.cliente.FidelizacionCliente;
import com.petsalud.clinica.cliente.UsuariosCliente;
import com.petsalud.clinica.dto.CitaRequest;
import com.petsalud.clinica.dto.Disponibilidad;
import com.petsalud.clinica.dto.MascotaResumen;
import com.petsalud.clinica.dto.ServicioDemandado;
import com.petsalud.clinica.dto.UsuarioResumen;
import com.petsalud.clinica.entity.Cita;
import com.petsalud.clinica.entity.EstadoCita;
import com.petsalud.clinica.entity.TipoServicio;
import com.petsalud.clinica.repository.CitaRepository;
import com.petsalud.common.seguridad.Permisos;
import com.petsalud.common.seguridad.Roles;
import com.petsalud.common.web.RecursoNoEncontradoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class CitaService {

    static final LocalTime APERTURA = LocalTime.of(9, 0);
    static final LocalTime CIERRE = LocalTime.of(18, 0);
    static final int BLOQUE_MINUTOS = 30;

    private static final Logger log = LoggerFactory.getLogger(CitaService.class);

    private final CitaRepository citas;
    private final UsuariosCliente usuarios;
    private final FidelizacionCliente fidelizacion;
    private final Clock reloj;

    public CitaService(CitaRepository citas, UsuariosCliente usuarios, FidelizacionCliente fidelizacion, Clock reloj) {
        this.citas = citas;
        this.usuarios = usuarios;
        this.fidelizacion = fidelizacion;
        this.reloj = reloj;
    }

    /**
     * Agenda una cita: valida horario de atención, que la mascota exista (y sea del cliente que agenda),
     * que el profesional sea un veterinario activo y que no se superponga con otra cita suya.
     */
    @Transactional
    public Cita agendar(CitaRequest r) {
        if (r.mascotaId() == null || r.veterinarioId() == null || r.tipoServicio() == null) {
            throw new IllegalArgumentException("mascotaId, veterinarioId y tipoServicio son obligatorios");
        }
        if (r.motivo() == null || r.motivo().isBlank()) {
            throw new IllegalArgumentException("El motivo de la cita es obligatorio");
        }
        validarHorario(r.fechaHora(), r.tipoServicio());

        MascotaResumen mascota = usuarios.mascota(r.mascotaId());
        if (Permisos.esCliente()) {
            Permisos.verificarAccesoAUsuario(mascota.propietarioId());
        }
        UsuarioResumen veterinario = usuarios.usuario(r.veterinarioId());
        if (!Roles.VETERINARIO.equals(veterinario.rol()) || !veterinario.activo()) {
            throw new IllegalArgumentException("El profesional indicado no es un veterinario activo");
        }
        Cita nueva = Cita.builder().mascotaId(mascota.id()).clienteId(mascota.propietarioId()).veterinarioId(veterinario.id())
                .sucursalId(r.sucursalId()).fechaHora(r.fechaHora()).tipoServicio(r.tipoServicio()).motivo(r.motivo()).build();
        if (haySuperposicion(veterinario.id(), r.fechaHora(), nueva.fin())) {
            throw new IllegalStateException("El veterinario ya tiene una cita en ese horario");
        }
        return citas.save(nueva);
    }

    private void validarHorario(LocalDateTime inicio, TipoServicio servicio) {
        if (inicio == null || !inicio.isAfter(LocalDateTime.now(reloj))) {
            throw new IllegalArgumentException("La cita debe agendarse en una fecha y hora futura");
        }
        LocalDateTime fin = inicio.plusMinutes(servicio.getDuracionMinutos());
        if (inicio.getDayOfWeek() == DayOfWeek.SUNDAY || inicio.toLocalTime().isBefore(APERTURA)
                || fin.toLocalTime().isAfter(CIERRE) || !fin.toLocalDate().equals(inicio.toLocalDate())) {
            throw new IllegalArgumentException("Fuera del horario de atención (lunes a sábado, 09:00 a 18:00)");
        }
    }

    private boolean haySuperposicion(Long veterinarioId, LocalDateTime inicio, LocalDateTime fin) {
        LocalDate dia = inicio.toLocalDate();
        return citas.findByVeterinarioIdAndEstadoAndFechaHoraBetween(veterinarioId, EstadoCita.AGENDADA,
                        dia.atStartOfDay(), dia.atTime(LocalTime.MAX)).stream()
                .anyMatch(c -> c.seSuperponeCon(inicio, fin));
    }

    /** Bloques de 30 minutos libres del veterinario en un día, considerando la duración de sus citas. */
    public Disponibilidad disponibilidad(Long veterinarioId, LocalDate fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha es obligatoria");
        }
        List<String> libres = new ArrayList<>();
        if (fecha.getDayOfWeek() != DayOfWeek.SUNDAY) {
            List<Cita> ocupadas = citas.findByVeterinarioIdAndEstadoAndFechaHoraBetween(veterinarioId, EstadoCita.AGENDADA,
                    fecha.atStartOfDay(), fecha.atTime(LocalTime.MAX));
            LocalDateTime ahora = LocalDateTime.now(reloj);
            for (LocalTime h = APERTURA; h.isBefore(CIERRE); h = h.plusMinutes(BLOQUE_MINUTOS)) {
                LocalDateTime inicio = fecha.atTime(h);
                LocalDateTime fin = inicio.plusMinutes(BLOQUE_MINUTOS);
                if (inicio.isAfter(ahora) && ocupadas.stream().noneMatch(c -> c.seSuperponeCon(inicio, fin))) {
                    libres.add(h.toString());
                }
            }
        }
        return new Disponibilidad(veterinarioId, fecha, libres);
    }

    /** Obtiene una cita; un CLIENTE solo puede ver las suyas. */
    public Cita obtener(Long id) {
        Cita cita = citas.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada"));
        Permisos.verificarAccesoAUsuario(cita.getClienteId());
        return cita;
    }

    /**
     * Cambia el estado. Al completar una cita se acreditan los puntos del servicio en ms-fidelizacion;
     * si ese servicio no responde, la cita se completa igual y los puntos quedan pendientes para el reintento.
     */
    @Transactional
    public Cita cambiarEstado(Long id, String estado) {
        EstadoCita nuevo = EstadoCita.desdeTexto(estado);
        Cita cita = obtener(id);
        cita.cambiarEstado(nuevo);
        if (nuevo == EstadoCita.COMPLETADA) {
            acreditarPuntos(cita);
        }
        return citas.save(cita);
    }

    @Transactional
    public Cita cancelar(Long id) {
        Cita cita = obtener(id);
        if (!Permisos.tieneAlgunRol(Roles.CLIENTE, Roles.RECEPCIONISTA, Roles.ADMIN)) {
            throw new AccessDeniedException("No puede cancelar citas");
        }
        cita.cambiarEstado(EstadoCita.CANCELADA);
        return citas.save(cita);
    }

    /** Devuelve true si los puntos quedaron acreditados. */
    boolean acreditarPuntos(Cita cita) {
        try {
            fidelizacion.acreditarPuntos(cita.getClienteId(), cita.getTipoServicio().getPuntos(),
                    "Puntos por servicio: " + cita.getTipoServicio().getNombre(), "cita-" + cita.getId());
            cita.setPuntosAcreditados(true);
        } catch (RuntimeException e) {
            log.warn("No se pudieron acreditar los puntos de la cita {}; se reintentará: {}", cita.getId(), e.getMessage());
            cita.setPuntosAcreditados(false);
        }
        return cita.isPuntosAcreditados();
    }

    public List<Cita> todas() {
        return citas.findAll();
    }

    public List<Cita> deMascota(Long mascotaId) {
        if (Permisos.esCliente()) {
            Permisos.verificarAccesoAUsuario(usuarios.mascota(mascotaId).propietarioId());
        }
        return citas.findByMascotaIdOrderByFechaHoraDesc(mascotaId);
    }

    public List<Cita> deCliente(Long clienteId) {
        Permisos.verificarAccesoAUsuario(clienteId);
        return citas.findByClienteIdOrderByFechaHoraDesc(clienteId);
    }

    public List<Cita> deVeterinario(Long veterinarioId) {
        return citas.findByVeterinarioIdOrderByFechaHoraAsc(veterinarioId);
    }

    public List<Cita> entreFechas(LocalDateTime inicio, LocalDateTime fin) {
        if (inicio == null || fin == null || fin.isBefore(inicio)) {
            throw new IllegalArgumentException("Rango de fechas inválido: 'fin' debe ser posterior a 'inicio'");
        }
        return citas.findByFechaHoraBetweenOrderByFechaHoraAsc(inicio, fin);
    }

    public List<ServicioDemandado> serviciosMasSolicitados() {
        return citas.contarPorServicio().stream()
                .map(f -> new ServicioDemandado(String.valueOf(f[0]), ((Number) f[1]).longValue())).toList();
    }
}
