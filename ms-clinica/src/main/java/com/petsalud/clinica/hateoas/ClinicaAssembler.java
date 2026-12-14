package com.petsalud.clinica.hateoas;

import com.petsalud.clinica.controller.CitaController;
import com.petsalud.clinica.controller.ExpedienteController;
import com.petsalud.clinica.entity.Cita;
import com.petsalud.clinica.entity.EstadoCita;
import com.petsalud.clinica.entity.ExpedienteMedico;
import com.petsalud.common.seguridad.Permisos;
import com.petsalud.common.seguridad.Roles;
import org.springframework.hateoas.EntityModel;
import org.springframework.stereotype.Component;

import static com.petsalud.common.web.EnlacesGateway.enlace;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Enlaces de citas y registros médicos. Dependen del estado (solo una cita AGENDADA se puede completar o cancelar)
 * y del rol (no se ofrecen enlaces que el usuario no puede seguir).
 */
@Component
public class ClinicaAssembler {

    public EntityModel<Cita> cita(Cita c) {
        EntityModel<Cita> m = EntityModel.of(c, linkTo(methodOn(CitaController.class).obtenerCita(c.getId())).withSelfRel());
        m.add(enlace("/api/mascotas/" + c.getMascotaId(), "mascota"));
        m.add(linkTo(methodOn(CitaController.class).citasDeMascota(c.getMascotaId())).withRel("citas-mascota"));
        m.add(linkTo(methodOn(ExpedienteController.class).historial(c.getMascotaId(), null)).withRel("historial-clinico"));
        if (c.getSucursalId() != null) {
            m.add(enlace("/api/sucursales/" + c.getSucursalId(), "sucursal"));
        }
        if (Permisos.tieneAlgunRol(Roles.VETERINARIO, Roles.RECEPCIONISTA, Roles.ADMIN)) {
            m.add(linkTo(methodOn(CitaController.class).agendaVeterinario(c.getVeterinarioId())).withRel("agenda-veterinario"));
        }
        if (c.getEstado() == EstadoCita.AGENDADA) {
            if (Permisos.esPersonalClinico()) {
                m.add(linkTo(methodOn(CitaController.class).cambiarEstado(c.getId(), "COMPLETADA")).withRel("completar"));
            }
            if (Permisos.tieneAlgunRol(Roles.VETERINARIO)) {
                m.add(linkTo(methodOn(ExpedienteController.class).registrar(null)).withRel("registrar-atencion"));
            }
            if (Permisos.tieneAlgunRol(Roles.CLIENTE, Roles.RECEPCIONISTA, Roles.ADMIN)) {
                m.add(linkTo(methodOn(CitaController.class).cancelar(c.getId())).withRel("cancelar"));
            }
        }
        if (c.getEstado() == EstadoCita.COMPLETADA && c.getClienteId() != null) {
            m.add(enlace("/api/recompensas/usuario/" + c.getClienteId() + "/saldo", "puntos-cliente"));
        }
        return m;
    }

    public EntityModel<ExpedienteMedico> expediente(ExpedienteMedico e) {
        EntityModel<ExpedienteMedico> m = EntityModel.of(e,
                linkTo(methodOn(ExpedienteController.class).obtenerRegistro(e.getId())).withSelfRel(),
                linkTo(methodOn(ExpedienteController.class).historial(e.getMascotaId(), null)).withRel("historial-mascota"),
                enlace("/api/mascotas/" + e.getMascotaId(), "mascota"));
        if (e.getCitaId() != null) {
            m.add(linkTo(methodOn(CitaController.class).obtenerCita(e.getCitaId())).withRel("cita"));
        }
        if (e.getTipo() != null && e.getTipo().requiereProximaDosis()) {
            m.add(linkTo(methodOn(ExpedienteController.class).historial(e.getMascotaId(), e.getTipo())).withRel("historial-" + e.getTipo().name().toLowerCase()));
        }
        if (Permisos.esAdmin()) {
            m.add(linkTo(methodOn(ExpedienteController.class).auditoria(e.getMascotaId())).withRel("auditoria"));
        }
        return m;
    }
}
