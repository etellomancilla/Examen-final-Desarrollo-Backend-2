package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.EjemplosOpenApi;
import com.petsalud.backendpetsalud.dto.CitaRequest;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.CitaModelAssembler;
import com.petsalud.backendpetsalud.service.CitaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.Link;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/citas")
@Tag(name = "Citas", description = "Agendamiento y seguimiento de citas veterinarias (estados: AGENDADA, COMPLETADA, CANCELADA)")
public class CitaController {

    @Autowired
    private CitaService citaService;

    @Autowired
    private CitaModelAssembler assembler;

    @Operation(operationId = "listarCitas", summary = "Listar todas las citas",
            description = "Devuelve todas las citas de la clínica en formato HAL. Solo VETERINARIO y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Colección de citas con enlaces HATEOAS",
                    content = @Content(mediaType = "application/hal+json",
                            schema = @Schema(ref = "#/components/schemas/CollectionModelEntityModelCita"),
                            examples = @ExampleObject(name = "Colección de citas", value = EjemplosOpenApi.LISTA_CITAS)))
    })
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarTodas() {
        return ResponseEntity.ok(coleccion(citaService.listarTodas(),
                linkTo(methodOn(CitaController.class).listarTodas()).withSelfRel()));
    }

    @Operation(summary = "Obtener una cita por id",
            description = "Devuelve la cita con enlaces a su mascota, al expediente de la mascota y a la agenda del "
                    + "veterinario. Mientras está AGENDADA incluye también las acciones 'completar' y 'cancelar'.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita encontrada",
                    content = @Content(mediaType = "application/hal+json",
                            schema = @Schema(ref = "#/components/schemas/EntityModelCita"),
                            examples = @ExampleObject(name = "Cita agendada vista por un veterinario", value = EjemplosOpenApi.CITA))),
            @ApiResponse(responseCode = "404", description = "No existe una cita con ese id")
    })
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Cita>> obtenerCitaPorId(
            @Parameter(description = "Identificador de la cita", example = "15") @PathVariable Long id) {
        Cita cita = citaService.obtenerCitaPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada"));
        return ResponseEntity.ok(assembler.toModel(cita));
    }

    @Operation(summary = "Agendar una cita",
            description = "Crea una cita en estado AGENDADA. La fecha debe ser futura, el usuario indicado debe tener rol "
                    + "VETERINARIO y ese veterinario no puede tener otra cita activa a la misma hora. Solo CLIENTE y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cita creada; la cabecera Location apunta al nuevo recurso",
                    content = @Content(mediaType = "application/hal+json",
                            schema = @Schema(ref = "#/components/schemas/EntityModelCita"),
                            examples = @ExampleObject(name = "Cita creada", value = EjemplosOpenApi.CITA))),
            @ApiResponse(responseCode = "400", description = "Datos inválidos: fecha pasada, motivo vacío o el usuario no es veterinario"),
            @ApiResponse(responseCode = "404", description = "La mascota o el veterinario no existen"),
            @ApiResponse(responseCode = "409", description = "El veterinario ya tiene una cita agendada en ese horario")
    })
    @PostMapping
    public ResponseEntity<EntityModel<Cita>> agendarCita(@RequestBody CitaRequest solicitud) {
        solicitud.validar();
        Cita cita = citaService.agendarCita(solicitud.mascotaId(), solicitud.veterinarioId(),
                solicitud.fechaHora(), solicitud.motivo());
        EntityModel<Cita> modelo = assembler.toModel(cita);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Cambiar el estado de una cita",
            description = "Solo una cita AGENDADA puede pasar a COMPLETADA o CANCELADA. Solo VETERINARIO y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado"),
            @ApiResponse(responseCode = "400", description = "Estado inexistente"),
            @ApiResponse(responseCode = "404", description = "No existe una cita con ese id"),
            @ApiResponse(responseCode = "409", description = "La cita ya está COMPLETADA o CANCELADA")
    })
    @PutMapping("/{id}/estado")
    public ResponseEntity<EntityModel<Cita>> actualizarEstadoCita(
            @Parameter(description = "Identificador de la cita", example = "15") @PathVariable Long id,
            @Parameter(description = "Nuevo estado: COMPLETADA o CANCELADA", example = "COMPLETADA") @RequestParam String estado) {
        return ResponseEntity.ok(assembler.toModel(citaService.actualizarEstadoCita(id, estado)));
    }

    @Operation(summary = "Cancelar una cita",
            description = "Marca la cita como CANCELADA. No borra el registro, para conservar el historial.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita cancelada"),
            @ApiResponse(responseCode = "404", description = "No existe una cita con ese id"),
            @ApiResponse(responseCode = "409", description = "La cita ya estaba COMPLETADA o CANCELADA")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<EntityModel<Cita>> cancelarCita(
            @Parameter(description = "Identificador de la cita", example = "15") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(citaService.cancelarCita(id)));
    }

    @Operation(summary = "Listar las citas de una mascota")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de citas de la mascota")})
    @GetMapping("/mascota/{mascotaId}")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasPorMascota(
            @Parameter(description = "Identificador de la mascota", example = "1") @PathVariable Long mascotaId) {
        return ResponseEntity.ok(coleccion(citaService.listarCitasPorMascota(mascotaId),
                linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withSelfRel()));
    }

    @Operation(summary = "Listar la agenda de un veterinario", description = "Solo VETERINARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de citas del veterinario")})
    @GetMapping("/veterinario/{veterinarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasPorVeterinario(
            @Parameter(description = "Identificador del veterinario", example = "3") @PathVariable Long veterinarioId) {
        return ResponseEntity.ok(coleccion(citaService.listarCitasPorVeterinario(veterinarioId),
                linkTo(methodOn(CitaController.class).listarCitasPorVeterinario(veterinarioId)).withSelfRel()));
    }

    @Operation(summary = "Listar citas entre dos fechas", description = "Solo VETERINARIO y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Colección de citas en el rango"),
            @ApiResponse(responseCode = "400", description = "Fechas mal formadas o 'fin' anterior a 'inicio'")
    })
    @GetMapping("/entre-fechas")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasEntreFechas(
            @Parameter(description = "Inicio del rango (ISO 8601)", example = "2026-12-01T00:00:00") @RequestParam String inicio,
            @Parameter(description = "Fin del rango (ISO 8601)", example = "2026-12-31T23:59:59") @RequestParam String fin) {
        List<Cita> citas = citaService.listarCitasEntreFechas(LocalDateTime.parse(inicio), LocalDateTime.parse(fin));
        return ResponseEntity.ok(coleccion(citas,
                linkTo(methodOn(CitaController.class).listarCitasEntreFechas(inicio, fin)).withSelfRel()));
    }

    private CollectionModel<EntityModel<Cita>> coleccion(List<Cita> citas, Link self) {
        return CollectionModel.of(citas.stream().map(assembler::toModel).toList(), self);
    }
}
