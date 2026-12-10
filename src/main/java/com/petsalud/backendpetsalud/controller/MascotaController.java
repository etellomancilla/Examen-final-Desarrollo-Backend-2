package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.MascotaModelAssembler;
import com.petsalud.backendpetsalud.security.ControlAccesoPropietario;
import com.petsalud.backendpetsalud.service.MascotaService;
import org.springframework.security.core.Authentication;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
@RequestMapping("/api/mascotas")
@Tag(name = "Mascotas", description = "Perfiles de mascotas y su relación con los propietarios")
public class MascotaController {

    @Autowired
    private MascotaService mascotaService;

    @Autowired
    private ControlAccesoPropietario controlAcceso;

    @Autowired
    private MascotaModelAssembler assembler;

    @Operation(operationId = "listarMascotas", summary = "Listar todas las mascotas", description = "Solo VETERINARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de mascotas con enlaces HATEOAS")})
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Mascota>>> listarTodas() {
        return ResponseEntity.ok(coleccion(mascotaService.listarTodas(),
                linkTo(methodOn(MascotaController.class).listarTodas()).withSelfRel()));
    }

    @Operation(summary = "Registrar una mascota",
            description = "Crea la mascota y la asigna al propietario indicado. Un CLIENTE solo puede registrar mascotas a su nombre.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Mascota creada; la cabecera Location apunta al nuevo recurso"),
            @ApiResponse(responseCode = "400", description = "Falta el nombre o la especie, o la fecha de nacimiento es futura"),
            @ApiResponse(responseCode = "404", description = "El propietario no existe")
    })
    @PostMapping("/propietario/{propietarioId}")
    public ResponseEntity<EntityModel<Mascota>> registrarMascota(
            @Parameter(description = "Identificador del propietario", example = "2") @PathVariable Long propietarioId,
            @RequestBody Mascota mascota,
            @Parameter(hidden = true) Authentication autenticacion) {
        controlAcceso.verificarAccesoAUsuario(propietarioId, autenticacion);
        EntityModel<Mascota> modelo = assembler.toModel(mascotaService.registrarMascota(mascota, propietarioId));
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Obtener una mascota por id",
            description = "Incluye enlaces a sus citas y, para el personal clínico, a su expediente médico.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota encontrada"),
            @ApiResponse(responseCode = "404", description = "No existe una mascota con ese id")
    })
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Mascota>> obtenerMascotaPorId(
            @Parameter(description = "Identificador de la mascota", example = "1") @PathVariable Long id) {
        Mascota mascota = mascotaService.obtenerMascotaPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Mascota no encontrada"));
        return ResponseEntity.ok(assembler.toModel(mascota));
    }

    @Operation(summary = "Actualizar el perfil de una mascota", description = "No cambia el propietario. Solo CLIENTE y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota actualizada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "404", description = "No existe una mascota con ese id")
    })
    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<Mascota>> actualizarMascota(
            @Parameter(description = "Identificador de la mascota", example = "1") @PathVariable Long id,
            @RequestBody Mascota mascota) {
        return ResponseEntity.ok(assembler.toModel(mascotaService.actualizarMascota(id, mascota)));
    }

    @Operation(summary = "Eliminar una mascota", description = "Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Mascota eliminada"),
            @ApiResponse(responseCode = "404", description = "No existe una mascota con ese id")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarMascota(
            @Parameter(description = "Identificador de la mascota", example = "1") @PathVariable Long id) {
        mascotaService.eliminarMascota(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Listar las mascotas de un propietario", description = "Un CLIENTE solo puede ver sus propias mascotas.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de mascotas del propietario")})
    @GetMapping("/propietario/{propietarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Mascota>>> listarMascotasPorPropietario(
            @Parameter(description = "Identificador del propietario", example = "2") @PathVariable Long propietarioId,
            @Parameter(hidden = true) Authentication autenticacion) {
        controlAcceso.verificarAccesoAUsuario(propietarioId, autenticacion);
        return ResponseEntity.ok(coleccion(mascotaService.listarMascotasPorPropietario(propietarioId),
                linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(propietarioId, null)).withSelfRel()));
    }

    private CollectionModel<EntityModel<Mascota>> coleccion(List<Mascota> mascotas, Link self) {
        return CollectionModel.of(mascotas.stream().map(assembler::toModel).toList(), self);
    }
}
