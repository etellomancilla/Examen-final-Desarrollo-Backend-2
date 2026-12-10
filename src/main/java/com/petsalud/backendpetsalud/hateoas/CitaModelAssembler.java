package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.EstadoCita;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Enlaces de una cita:
 * self, mascota, citas-mascota, expediente-mascota (personal clínico), agenda-veterinario (personal clínico),
 * completar (personal clínico) y cancelar solo mientras la cita está AGENDADA, y la colección de citas.
 */
@Component
public class CitaModelAssembler implements RepresentationModelAssembler<Cita, EntityModel<Cita>> {

    @Override
    public EntityModel<Cita> toModel(Cita cita) {
        Long id = cita.getId();
        EntityModel<Cita> modelo = EntityModel.of(cita,
                linkTo(methodOn(CitaController.class).obtenerCitaPorId(id)).withSelfRel());

        if (cita.getMascota() != null && cita.getMascota().getId() != null) {
            Long mascotaId = cita.getMascota().getId();
            modelo.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota"));
            modelo.add(linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withRel("citas-mascota"));
            if (Permisos.esPersonalClinico()) {
                modelo.add(linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId))
                        .withRel("expediente-mascota"));
            }
        }
        if (cita.getVeterinario() != null && cita.getVeterinario().getId() != null && Permisos.esPersonalClinico()) {
            modelo.add(linkTo(methodOn(CitaController.class).listarCitasPorVeterinario(cita.getVeterinario().getId()))
                    .withRel("agenda-veterinario"));
        }
        // Acciones según el estado: una cita COMPLETADA o CANCELADA ya no se puede modificar
        if (cita.getEstado() == EstadoCita.AGENDADA) {
            if (Permisos.esPersonalClinico()) {
                modelo.add(linkTo(methodOn(CitaController.class).actualizarEstadoCita(id, EstadoCita.COMPLETADA.name()))
                        .withRel("completar"));
            }
            modelo.add(linkTo(methodOn(CitaController.class).cancelarCita(id)).withRel("cancelar"));
        }
        if (Permisos.esPersonalClinico()) {
            modelo.add(linkTo(methodOn(CitaController.class).listarTodas()).withRel("citas"));
        }
        return modelo;
    }
}
