package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.RecompensaController;
import com.petsalud.backendpetsalud.dto.SaldoPuntos;
import com.petsalud.backendpetsalud.entity.Recompensa;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/** Enlaces de un movimiento de puntos y del saldo de un cliente. */
@Component
public class RecompensaModelAssembler implements RepresentationModelAssembler<Recompensa, EntityModel<Recompensa>> {

    @Override
    public EntityModel<Recompensa> toModel(Recompensa recompensa) {
        EntityModel<Recompensa> modelo = EntityModel.of(recompensa,
                linkTo(methodOn(RecompensaController.class).obtenerRecompensaPorId(recompensa.getId())).withSelfRel());
        if (recompensa.getUsuario() != null && recompensa.getUsuario().getId() != null) {
            Long usuarioId = recompensa.getUsuario().getId();
            modelo.add(linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId, null))
                    .withRel("movimientos-usuario"));
            modelo.add(linkTo(methodOn(RecompensaController.class).consultarSaldo(usuarioId, null)).withRel("saldo"));
        }
        if (Permisos.esAdmin()) {
            modelo.add(linkTo(methodOn(RecompensaController.class).listarTodas()).withRel("recompensas"));
        }
        return modelo;
    }

    /** Saldo: self, movimientos y canjear (solo si hay puntos disponibles). */
    public EntityModel<SaldoPuntos> toModel(SaldoPuntos saldo) {
        Long usuarioId = saldo.usuarioId();
        EntityModel<SaldoPuntos> modelo = EntityModel.of(saldo,
                linkTo(methodOn(RecompensaController.class).consultarSaldo(usuarioId, null)).withSelfRel(),
                linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId, null)).withRel("movimientos"));
        if (saldo.saldo() > 0 && Permisos.tieneAlgunRol(Permisos.CLIENTE, Permisos.ADMIN)) {
            modelo.add(linkTo(methodOn(RecompensaController.class).canjearPuntos(usuarioId, null, null)).withRel("canjear"));
        }
        return modelo;
    }
}
