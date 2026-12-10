package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.EjemplosOpenApi;
import com.petsalud.backendpetsalud.dto.ExpedienteRequest;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.ExpedienteMedicoModelAssembler;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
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

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/expedientes")
@Tag(name = "Expedientes médicos", description = "Historial clínico de las mascotas. Información sensible: solo VETERINARIO y ADMIN")
public class ExpedienteMedicoController {

    @Autowired
    private ExpedienteMedicoService expedienteMedicoService;

    @Autowired
    private ExpedienteMedicoModelAssembler assembler;

    @Operation(summary = "Listar todos los registros médicos", description = "Solo VETERINARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de registros con enlaces HATEOAS")})
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listarTodos() {
        return ResponseEntity.ok(coleccion(expedienteMedicoService.listarTodos(),
                linkTo(methodOn(ExpedienteMedicoController.class).listarTodos()).withSelfRel()));
    }

    @Operation(summary = "Agregar un registro al expediente",
            description = "Registra diagnóstico, tratamiento y descripción de una consulta. El usuario indicado debe tener "
                    + "rol VETERINARIO y los tres campos clínicos son obligatorios. La fecha la asigna el servidor.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Registro creado; la cabecera Location apunta al nuevo recurso",
                    content = @Content(mediaType = "application/hal+json",
                            schema = @Schema(ref = "#/components/schemas/EntityModelExpedienteMedico"),
                            examples = @ExampleObject(name = "Registro creado", value = EjemplosOpenApi.EXPEDIENTE))),
            @ApiResponse(responseCode = "400", description = "Faltan datos clínicos o el usuario no es veterinario"),
            @ApiResponse(responseCode = "404", description = "La mascota o el veterinario no existen")
    })
    @PostMapping
    public ResponseEntity<EntityModel<ExpedienteMedico>> agregarRegistro(@RequestBody ExpedienteRequest solicitud) {
        solicitud.validar();
        ExpedienteMedico registro = expedienteMedicoService.agregarRegistro(
                solicitud.mascotaId(), solicitud.veterinarioId(), solicitud.aEntidad());
        EntityModel<ExpedienteMedico> modelo = assembler.toModel(registro);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Obtener un registro médico por id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registro encontrado",
                    content = @Content(mediaType = "application/hal+json",
                            schema = @Schema(ref = "#/components/schemas/EntityModelExpedienteMedico"),
                            examples = @ExampleObject(name = "Registro médico", value = EjemplosOpenApi.EXPEDIENTE))),
            @ApiResponse(responseCode = "404", description = "No existe un registro con ese id")
    })
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<ExpedienteMedico>> obtenerRegistroPorId(
            @Parameter(description = "Identificador del registro", example = "8") @PathVariable Long id) {
        ExpedienteMedico registro = expedienteMedicoService.obtenerRegistroPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Registro médico no encontrado"));
        return ResponseEntity.ok(assembler.toModel(registro));
    }

    @Operation(summary = "Ver el historial clínico de una mascota")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Registros de la mascota, del más antiguo al más reciente")})
    @GetMapping("/mascota/{mascotaId}")
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listarRegistrosPorMascota(
            @Parameter(description = "Identificador de la mascota", example = "1") @PathVariable Long mascotaId) {
        return ResponseEntity.ok(coleccion(expedienteMedicoService.listarRegistrosPorMascota(mascotaId),
                linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId)).withSelfRel()));
    }

    @Operation(summary = "Eliminar un registro médico", description = "Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Registro eliminado"),
            @ApiResponse(responseCode = "404", description = "No existe un registro con ese id")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarRegistro(
            @Parameter(description = "Identificador del registro", example = "8") @PathVariable Long id) {
        expedienteMedicoService.eliminarRegistro(id);
        return ResponseEntity.noContent().build();
    }

    private CollectionModel<EntityModel<ExpedienteMedico>> coleccion(List<ExpedienteMedico> registros, Link self) {
        return CollectionModel.of(registros.stream().map(assembler::toModel).toList(), self);
    }
}
