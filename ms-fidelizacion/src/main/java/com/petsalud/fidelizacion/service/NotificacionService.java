package com.petsalud.fidelizacion.service;

import com.petsalud.common.seguridad.Permisos;
import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.fidelizacion.cliente.UsuariosCliente;
import com.petsalud.fidelizacion.dto.UsuarioResumen;
import com.petsalud.fidelizacion.entity.Campania;
import com.petsalud.fidelizacion.entity.Notificacion;
import com.petsalud.fidelizacion.entity.TipoNotificacion;
import com.petsalud.fidelizacion.repository.CampaniaRepository;
import com.petsalud.fidelizacion.repository.NotificacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificacionService {

    private final NotificacionRepository notificaciones;
    private final CampaniaRepository campanias;
    private final UsuariosCliente usuarios;

    public NotificacionService(NotificacionRepository notificaciones, CampaniaRepository campanias, UsuariosCliente usuarios) {
        this.notificaciones = notificaciones;
        this.campanias = campanias;
        this.usuarios = usuarios;
    }

    @Transactional
    public Notificacion enviar(Long usuarioId, TipoNotificacion tipo, String titulo, String mensaje) {
        if (usuarioId == null || tipo == null || titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("Se requieren el destinatario, el tipo y el título");
        }
        return notificaciones.save(Notificacion.builder().usuarioId(usuarioId).tipo(tipo).titulo(titulo)
                .mensaje(mensaje).fecha(LocalDateTime.now()).build());
    }

    /**
     * Envía una campaña a todos los clientes activos. Las comunicaciones comerciales (promociones, adopción,
     * eventos) solo llegan a quienes aceptan recibirlas: se respeta el derecho de oposición del titular.
     */
    @Transactional
    public Campania crearCampania(TipoNotificacion tipo, String titulo, String mensaje) {
        if (tipo == null || titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("La campaña requiere tipo y título");
        }
        List<UsuarioResumen> destinatarios = usuarios.clientes(tipo.esComercial());
        Campania campania = campanias.save(Campania.builder().tipo(tipo).titulo(titulo).mensaje(mensaje)
                .destinatarios(destinatarios.size()).fecha(LocalDateTime.now()).build());
        destinatarios.forEach(u -> notificaciones.save(Notificacion.builder().usuarioId(u.id()).tipo(tipo)
                .titulo(titulo).mensaje(mensaje).fecha(LocalDateTime.now()).campaniaId(campania.getId()).build()));
        return campania;
    }

    public List<Campania> campanias() {
        return campanias.findAll();
    }

    public List<Notificacion> deUsuario(Long usuarioId, boolean soloNoLeidas) {
        Permisos.verificarAccesoAUsuario(usuarioId);
        return soloNoLeidas ? notificaciones.findByUsuarioIdAndLeidaFalseOrderByFechaDesc(usuarioId)
                : notificaciones.findByUsuarioIdOrderByFechaDesc(usuarioId);
    }

    public Notificacion obtener(Long id) {
        Notificacion n = notificaciones.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Notificación no encontrada"));
        Permisos.verificarAccesoAUsuario(n.getUsuarioId());
        return n;
    }

    /** Un cliente solo puede marcar como leídas sus propias notificaciones. */
    @Transactional
    public Notificacion marcarLeida(Long id) {
        Notificacion n = obtener(id);
        n.setLeida(true);
        return notificaciones.save(n);
    }

    public void eliminar(Long id) {
        if (!notificaciones.existsById(id)) {
            throw new RecursoNoEncontradoException("Notificación no encontrada");
        }
        notificaciones.deleteById(id);
    }
}
