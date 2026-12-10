package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.controller.NotificacionController;
import com.petsalud.backendpetsalud.controller.RecompensaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.controller.VentaController;
import com.petsalud.backendpetsalud.entity.Usuario;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/** Enlaces de un usuario: self, mascotas, ventas, saldo-puntos, notificaciones y la colección de usuarios (ADMIN). */
@Component
public class UsuarioModelAssembler implements RepresentationModelAssembler<Usuario, EntityModel<Usuario>> {

    @Override
    public EntityModel<Usuario> toModel(Usuario usuario) {
        Long id = usuario.getId();
        EntityModel<Usuario> modelo = EntityModel.of(usuario,
                linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(id)).withSelfRel(),
                linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(id, null)).withRel("mascotas"),
                linkTo(methodOn(VentaController.class).listarVentasPorUsuario(id, null)).withRel("ventas"),
                linkTo(methodOn(RecompensaController.class).consultarSaldo(id, null)).withRel("saldo-puntos"),
                linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(id, null)).withRel("notificaciones"));
        if (Permisos.esAdmin()) {
            modelo.add(linkTo(methodOn(UsuarioController.class).listarUsuarios()).withRel("usuarios"));
        }
        return modelo;
    }
}
