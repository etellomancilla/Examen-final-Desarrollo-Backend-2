package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.entity.Mascota;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Enlaces de una mascota: self, mascotas-propietario, citas, agendar-cita (cliente/admin),
 * expediente (personal clínico) y la colección de mascotas (personal clínico).
 */
@Component
public class MascotaModelAssembler implements RepresentationModelAssembler<Mascota, EntityModel<Mascota>> {

    @Override
    public EntityModel<Mascota> toModel(Mascota mascota) {
        Long id = mascota.getId();
        EntityModel<Mascota> modelo = EntityModel.of(mascota,
                linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(id)).withSelfRel());
        if (mascota.getPropietario() != null && mascota.getPropietario().getId() != null) {
            modelo.add(linkTo(methodOn(MascotaController.class)
                    .listarMascotasPorPropietario(mascota.getPropietario().getId(), null)).withRel("mascotas-propietario"));
        }
        modelo.add(linkTo(methodOn(CitaController.class).listarCitasPorMascota(id)).withRel("citas"));
        if (Permisos.tieneAlgunRol(Permisos.CLIENTE, Permisos.ADMIN)) {
            modelo.add(linkTo(methodOn(CitaController.class).agendarCita(null)).withRel("agendar-cita"));
        }
        if (Permisos.esPersonalClinico()) {
            modelo.add(linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(id)).withRel("expediente"));
            modelo.add(linkTo(methodOn(MascotaController.class).listarTodas()).withRel("mascotas"));
        }
        return modelo;
    }
}
