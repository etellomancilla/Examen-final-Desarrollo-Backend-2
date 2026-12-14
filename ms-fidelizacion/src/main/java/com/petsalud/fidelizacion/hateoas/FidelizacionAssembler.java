package com.petsalud.fidelizacion.hateoas;

import com.petsalud.common.seguridad.Permisos;
import com.petsalud.common.seguridad.Roles;
import com.petsalud.fidelizacion.controller.NotificacionController;
import com.petsalud.fidelizacion.controller.RecompensaController;
import com.petsalud.fidelizacion.dto.SaldoPuntos;
import com.petsalud.fidelizacion.entity.Campania;
import com.petsalud.fidelizacion.entity.Notificacion;
import com.petsalud.fidelizacion.entity.Recompensa;
import org.springframework.hateoas.EntityModel;
import org.springframework.stereotype.Component;

import static com.petsalud.common.web.EnlacesGateway.enlace;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/** Enlaces HATEOAS de movimientos de puntos, saldo, notificaciones y campañas. */
@Component
public class FidelizacionAssembler {

    public EntityModel<Recompensa> recompensa(Recompensa r) {
        EntityModel<Recompensa> m = EntityModel.of(r,
                linkTo(methodOn(RecompensaController.class).obtenerMovimiento(r.getId())).withSelfRel(),
                linkTo(methodOn(RecompensaController.class).saldo(r.getUsuarioId())).withRel("saldo"),
                linkTo(methodOn(RecompensaController.class).movimientos(r.getUsuarioId())).withRel("movimientos-usuario"));
        if (r.getReferencia() != null && r.getReferencia().startsWith("venta-")) {
            m.add(enlace("/api/ventas/" + r.getReferencia().substring(6), "venta"));
        } else if (r.getReferencia() != null && r.getReferencia().startsWith("cita-")) {
            m.add(enlace("/api/citas/" + r.getReferencia().substring(5), "cita"));
        }
        return m;
    }

    /** Saldo: la acción canjear aparece solo si hay puntos disponibles y quien consulta puede canjear. */
    public EntityModel<SaldoPuntos> saldo(SaldoPuntos s) {
        EntityModel<SaldoPuntos> m = EntityModel.of(s,
                linkTo(methodOn(RecompensaController.class).saldo(s.usuarioId())).withSelfRel(),
                linkTo(methodOn(RecompensaController.class).movimientos(s.usuarioId())).withRel("movimientos"));
        if (s.saldo() > 0 && Permisos.tieneAlgunRol(Roles.CLIENTE, Roles.ADMIN)) {
            m.add(linkTo(methodOn(RecompensaController.class).canjear(s.usuarioId(), null)).withRel("canjear"));
        }
        return m;
    }

    public EntityModel<Notificacion> notificacion(Notificacion n) {
        EntityModel<Notificacion> m = EntityModel.of(n,
                linkTo(methodOn(NotificacionController.class).obtenerNotificacion(n.getId())).withSelfRel(),
                linkTo(methodOn(NotificacionController.class).deUsuario(n.getUsuarioId(), false)).withRel("notificaciones-usuario"));
        if (!n.isLeida()) {
            m.add(linkTo(methodOn(NotificacionController.class).marcarLeida(n.getId())).withRel("marcar-leida"));
        }
        return m;
    }

    public EntityModel<Campania> campania(Campania c) {
        return EntityModel.of(c, linkTo(methodOn(NotificacionController.class).listarCampanias()).withRel("campanias"));
    }
}
