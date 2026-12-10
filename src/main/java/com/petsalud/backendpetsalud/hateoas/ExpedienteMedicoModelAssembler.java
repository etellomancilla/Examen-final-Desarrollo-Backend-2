package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/** Enlaces de un registro médico: self, mascota, historial-mascota, citas-mascota y la colección de expedientes. */
@Component
public class ExpedienteMedicoModelAssembler
        implements RepresentationModelAssembler<ExpedienteMedico, EntityModel<ExpedienteMedico>> {

    @Override
    public EntityModel<ExpedienteMedico> toModel(ExpedienteMedico registro) {
        EntityModel<ExpedienteMedico> modelo = EntityModel.of(registro,
                linkTo(methodOn(ExpedienteMedicoController.class).obtenerRegistroPorId(registro.getId())).withSelfRel());
        if (registro.getMascota() != null && registro.getMascota().getId() != null) {
            Long mascotaId = registro.getMascota().getId();
            modelo.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota"));
            modelo.add(linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId))
                    .withRel("historial-mascota"));
            modelo.add(linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withRel("citas-mascota"));
        }
        modelo.add(linkTo(methodOn(ExpedienteMedicoController.class).listarTodos()).withRel("expedientes"));
        return modelo;
    }
}
