package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.NotificacionController;
import com.petsalud.backendpetsalud.entity.Notificacion;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/** Enlaces de una notificación: self, notificaciones-usuario, no-leidas y marcar-leida (solo si no está leída). */
@Component
public class NotificacionModelAssembler implements RepresentationModelAssembler<Notificacion, EntityModel<Notificacion>> {

    @Override
    public EntityModel<Notificacion> toModel(Notificacion notificacion) {
        Long id = notificacion.getId();
        EntityModel<Notificacion> modelo = EntityModel.of(notificacion,
                linkTo(methodOn(NotificacionController.class).obtenerNotificacionPorId(id)).withSelfRel());
        if (notificacion.getUsuario() != null && notificacion.getUsuario().getId() != null) {
            Long usuarioId = notificacion.getUsuario().getId();
            modelo.add(linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(usuarioId, null))
                    .withRel("notificaciones-usuario"));
            modelo.add(linkTo(methodOn(NotificacionController.class).listarNotificacionesNoLeidas(usuarioId, null))
                    .withRel("no-leidas"));
        }
        if (!Boolean.TRUE.equals(notificacion.getLeida())) {
            modelo.add(linkTo(methodOn(NotificacionController.class).marcarComoLeida(id)).withRel("marcar-leida"));
        }
        return modelo;
    }
}
