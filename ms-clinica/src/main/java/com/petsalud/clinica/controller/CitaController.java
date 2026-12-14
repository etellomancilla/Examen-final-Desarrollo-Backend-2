package com.petsalud.clinica.controller;

import com.petsalud.clinica.dto.CitaRequest;
import com.petsalud.clinica.dto.Disponibilidad;
import com.petsalud.clinica.dto.ServicioDemandado;
import com.petsalud.clinica.entity.Cita;
import com.petsalud.clinica.hateoas.ClinicaAssembler;
import com.petsalud.clinica.service.CitaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.Link;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@Tag(name = "Citas", description = "Agenda según disponibilidad del veterinario, estados y puntos por servicios")
public class CitaController {

    private final CitaService service;
    private final ClinicaAssembler assembler;

    public CitaController(CitaService service, ClinicaAssembler assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @Operation(operationId = "listarCitas", summary = "Listar todas las citas", description = "VETERINARIO, RECEPCIONISTA y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de citas")})
    @GetMapping("/api/citas")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitas() {
        return ResponseEntity.ok(coleccion(service.todas(), linkTo(methodOn(CitaController.class).listarCitas()).withSelfRel()));
    }

    @Operation(summary = "Agendar una cita",
            description = "Valida horario de atención (lun-sáb 09:00-18:00), que la mascota exista y sea del cliente que agenda, "
                    + "que el profesional sea un veterinario activo y que no se superponga con otra cita suya según la duración del servicio. "
                    + "CLIENTE (sus mascotas), RECEPCIONISTA y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cita agendada; Location apunta al nuevo recurso"),
            @ApiResponse(responseCode = "400", description = "Datos faltantes, fecha pasada, fuera de horario o el profesional no es veterinario"),
            @ApiResponse(responseCode = "404", description = "La mascota o el veterinario no existen"),
            @ApiResponse(responseCode = "409", description = "El veterinario ya tiene una cita que se superpone"),
            @ApiResponse(responseCode = "503", description = "ms-usuarios no disponible")
    })
    @PostMapping("/api/citas")
    public ResponseEntity<EntityModel<Cita>> agendar(@RequestBody CitaRequest solicitud) {
        EntityModel<Cita> m = assembler.cita(service.agendar(solicitud));
        return ResponseEntity.created(m.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(m);
    }

    @Operation(summary = "Obtener una cita", description = "Un CLIENTE solo ve las suyas. Las acciones disponibles dependen del estado y del rol.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita con enlaces a la mascota, historial clínico y acciones"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @GetMapping("/api/citas/{id}")
    public ResponseEntity<EntityModel<Cita>> obtenerCita(@Parameter(example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.cita(service.obtener(id)));
    }

    @Operation(summary = "Cambiar el estado de una cita",
            description = "VETERINARIO y ADMIN. Al COMPLETAR se acreditan los puntos del servicio en ms-fidelizacion "
                    + "(si no responde, la cita se completa igual y los puntos se reintentan).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado"),
            @ApiResponse(responseCode = "400", description = "Estado inexistente"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "La cita ya está COMPLETADA o CANCELADA")
    })
    @PutMapping("/api/citas/{id}/estado")
    public ResponseEntity<EntityModel<Cita>> cambiarEstado(@Parameter(example = "1") @PathVariable Long id,
                                                           @Parameter(example = "COMPLETADA") @RequestParam String estado) {
        return ResponseEntity.ok(assembler.cita(service.cambiarEstado(id, estado)));
    }

    @Operation(summary = "Cancelar una cita", description = "La marca como CANCELADA sin borrarla. CLIENTE (las suyas), RECEPCIONISTA y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita cancelada"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "Ya estaba COMPLETADA o CANCELADA")
    })
    @DeleteMapping("/api/citas/{id}")
    public ResponseEntity<EntityModel<Cita>> cancelar(@Parameter(example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.cita(service.cancelar(id)));
    }

    @Operation(summary = "Citas de una mascota", description = "Un CLIENTE solo ve las de sus mascotas.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Citas de la mascota")})
    @GetMapping("/api/citas/mascota/{mascotaId}")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> citasDeMascota(@Parameter(example = "1") @PathVariable Long mascotaId) {
        return ResponseEntity.ok(coleccion(service.deMascota(mascotaId), linkTo(methodOn(CitaController.class).citasDeMascota(mascotaId)).withSelfRel()));
    }

    @Operation(summary = "Citas de un cliente", description = "Un CLIENTE solo ve las suyas.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Citas del cliente")})
    @GetMapping("/api/citas/cliente/{clienteId}")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> citasDeCliente(@Parameter(example = "5") @PathVariable Long clienteId) {
        return ResponseEntity.ok(coleccion(service.deCliente(clienteId), linkTo(methodOn(CitaController.class).citasDeCliente(clienteId)).withSelfRel()));
    }

    @Operation(summary = "Agenda de un veterinario", description = "VETERINARIO, RECEPCIONISTA y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Citas del veterinario")})
    @GetMapping("/api/citas/veterinario/{veterinarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> agendaVeterinario(@Parameter(example = "2") @PathVariable Long veterinarioId) {
        CollectionModel<EntityModel<Cita>> m = coleccion(service.deVeterinario(veterinarioId),
                linkTo(methodOn(CitaController.class).agendaVeterinario(veterinarioId)).withSelfRel());
        m.add(linkTo(methodOn(CitaController.class).disponibilidad(veterinarioId, LocalDate.now())).withRel("disponibilidad-hoy"));
        return ResponseEntity.ok(m);
    }

    @Operation(summary = "Citas entre dos fechas", description = "VETERINARIO, RECEPCIONISTA y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Citas en el rango"),
            @ApiResponse(responseCode = "400", description = "Rango inválido o fechas mal formadas")
    })
    @GetMapping("/api/citas/entre-fechas")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> entreFechas(
            @Parameter(example = "2026-12-01T00:00:00") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @Parameter(example = "2026-12-31T23:59:59") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin) {
        return ResponseEntity.ok(coleccion(service.entreFechas(inicio, fin), linkTo(methodOn(CitaController.class).entreFechas(inicio, fin)).withSelfRel()));
    }

    @Operation(summary = "Disponibilidad de un veterinario",
            description = "Bloques libres de 30 minutos en el día indicado. Cualquier usuario autenticado; incluye el enlace para agendar.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Bloques libres"),
            @ApiResponse(responseCode = "400", description = "Fecha mal formada")
    })
    @GetMapping("/api/veterinarios/{veterinarioId}/disponibilidad")
    public ResponseEntity<EntityModel<Disponibilidad>> disponibilidad(
            @Parameter(example = "2") @PathVariable Long veterinarioId,
            @Parameter(example = "2026-12-21") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ResponseEntity.ok(EntityModel.of(service.disponibilidad(veterinarioId, fecha),
                linkTo(methodOn(CitaController.class).disponibilidad(veterinarioId, fecha)).withSelfRel(),
                linkTo(methodOn(CitaController.class).disponibilidad(veterinarioId, fecha.plusDays(1))).withRel("dia-siguiente"),
                linkTo(methodOn(CitaController.class).agendar(null)).withRel("agendar-cita")));
    }

    @Operation(summary = "Servicios más solicitados", description = "Reporte de demanda de servicios veterinarios (citas no canceladas). Solo ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Servicios ordenados por cantidad de citas")})
    @GetMapping("/api/reportes/servicios-mas-solicitados")
    public ResponseEntity<CollectionModel<ServicioDemandado>> serviciosMasSolicitados() {
        return ResponseEntity.ok(CollectionModel.of(service.serviciosMasSolicitados(),
                linkTo(methodOn(CitaController.class).serviciosMasSolicitados()).withSelfRel()));
    }

    private CollectionModel<EntityModel<Cita>> coleccion(List<Cita> citas, Link self) {
        return CollectionModel.of(citas.stream().map(assembler::cita).toList(), self);
    }
}
