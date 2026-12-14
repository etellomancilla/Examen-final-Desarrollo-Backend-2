package com.petsalud.usuarios.hateoas;

import com.petsalud.common.seguridad.Permisos;
import com.petsalud.usuarios.controller.MascotaController;
import com.petsalud.usuarios.controller.UsuarioController;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static com.petsalud.common.web.EnlacesGateway.enlace;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Enlaces de un usuario. Para un CLIENTE incluye sus mascotas y, en otros microservicios,
 * sus compras, su saldo de puntos y sus notificaciones (enlaces vía API Gateway).
 */
@Component
public class UsuarioModelAssembler implements RepresentationModelAssembler<Usuario, EntityModel<Usuario>> {

    @Override
    public EntityModel<Usuario> toModel(Usuario usuario) {
        Long id = usuario.getId();
        EntityModel<Usuario> modelo = EntityModel.of(usuario,
                linkTo(methodOn(UsuarioController.class).obtenerUsuario(id)).withSelfRel());
        if (usuario.tieneRol(Rol.CLIENTE)) {
            modelo.add(linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(id)).withRel("mascotas"));
            modelo.add(enlace("/api/ventas/cliente/" + id, "compras"));
            modelo.add(enlace("/api/recompensas/usuario/" + id + "/saldo", "saldo-puntos"));
            modelo.add(enlace("/api/notificaciones/usuario/" + id, "notificaciones"));
        }
        if (Permisos.tieneAlgunRol("ADMIN", "RECEPCIONISTA")) {
            modelo.add(linkTo(methodOn(UsuarioController.class).listarUsuarios(null)).withRel("usuarios"));
        }
        return modelo;
    }
}
