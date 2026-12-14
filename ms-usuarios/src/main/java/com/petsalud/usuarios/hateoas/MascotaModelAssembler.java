package com.petsalud.usuarios.hateoas;

import com.petsalud.common.seguridad.Permisos;
import com.petsalud.common.seguridad.Roles;
import com.petsalud.usuarios.controller.MascotaController;
import com.petsalud.usuarios.entity.Mascota;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static com.petsalud.common.web.EnlacesGateway.enlace;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Enlaces de una mascota: sus citas y su historial clínico viven en ms-clinica, pero el cliente
 * navega hacia ellos sin conocer esa división gracias a los enlaces vía gateway.
 */
@Component
public class MascotaModelAssembler implements RepresentationModelAssembler<Mascota, EntityModel<Mascota>> {

    @Override
    public EntityModel<Mascota> toModel(Mascota mascota) {
        Long id = mascota.getId();
        EntityModel<Mascota> modelo = EntityModel.of(mascota,
                linkTo(methodOn(MascotaController.class).obtenerMascota(id)).withSelfRel());
        if (mascota.getPropietarioId() != null) {
            modelo.add(linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(mascota.getPropietarioId()))
                    .withRel("mascotas-propietario"));
        }
        modelo.add(enlace("/api/citas/mascota/" + id, "citas"));
        modelo.add(enlace("/api/expedientes/mascota/" + id, "historial-clinico"));
        if (Permisos.tieneAlgunRol(Roles.CLIENTE, Roles.RECEPCIONISTA, Roles.ADMIN)) {
            modelo.add(enlace("/api/citas", "agendar-cita"));
        }
        if (Permisos.tieneAlgunRol(Roles.VETERINARIO, Roles.RECEPCIONISTA, Roles.ADMIN)) {
            modelo.add(linkTo(methodOn(MascotaController.class).listarTodasLasMascotas()).withRel("mascotas"));
        }
        return modelo;
    }
}
