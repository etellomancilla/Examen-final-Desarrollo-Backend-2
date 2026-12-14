package com.petsalud.usuarios.controller;

import com.petsalud.usuarios.entity.Mascota;
import com.petsalud.usuarios.hateoas.MascotaModelAssembler;
import com.petsalud.usuarios.service.MascotaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/mascotas")
@Tag(name = "Mascotas", description = "Perfiles de mascotas y su relación con los propietarios")
public class MascotaController {

    private final MascotaService mascotaService;
    private final MascotaModelAssembler assembler;

    public MascotaController(MascotaService mascotaService, MascotaModelAssembler assembler) {
        this.mascotaService = mascotaService;
        this.assembler = assembler;
    }

    @Operation(operationId = "listarMascotas", summary = "Listar todas las mascotas", description = "VETERINARIO, RECEPCIONISTA y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de mascotas")})
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Mascota>>> listarTodasLasMascotas() {
        return ResponseEntity.ok(coleccion(mascotaService.listarTodas(),
                linkTo(methodOn(MascotaController.class).listarTodasLasMascotas()).withSelfRel()));
    }

    @Operation(summary = "Registrar una mascota", description = "Un CLIENTE solo puede registrarla a su nombre; recepción y ADMIN a nombre de cualquier cliente.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Mascota creada"),
            @ApiResponse(responseCode = "400", description = "Falta nombre o especie, fecha futura o el propietario no es cliente"),
            @ApiResponse(responseCode = "404", description = "El propietario no existe")
    })
    @PostMapping("/propietario/{propietarioId}")
    public ResponseEntity<EntityModel<Mascota>> registrarMascota(
            @Parameter(description = "Id del propietario", example = "5") @PathVariable Long propietarioId,
            @RequestBody Mascota mascota) {
        com.petsalud.common.seguridad.Permisos.verificarAccesoAUsuario(propietarioId);
        EntityModel<Mascota> modelo = assembler.toModel(mascotaService.registrar(propietarioId, mascota));
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Obtener una mascota por id", description = "Un CLIENTE solo puede ver sus propias mascotas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota encontrada, con enlaces a sus citas e historial clínico"),
            @ApiResponse(responseCode = "404", description = "No existe una mascota con ese id")
    })
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Mascota>> obtenerMascota(@Parameter(description = "Id", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(mascotaService.obtener(id)));
    }

    @Operation(summary = "Actualizar el perfil de una mascota", description = "No cambia el propietario.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota actualizada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "404", description = "No existe una mascota con ese id")
    })
    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<Mascota>> actualizarMascota(@Parameter(description = "Id", example = "1") @PathVariable Long id,
                                                           @RequestBody Mascota cambios) {
        return ResponseEntity.ok(assembler.toModel(mascotaService.actualizar(id, cambios)));
    }

    @Operation(summary = "Eliminar una mascota", description = "Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Mascota eliminada"),
            @ApiResponse(responseCode = "404", description = "No existe una mascota con ese id")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarMascota(@Parameter(description = "Id", example = "1") @PathVariable Long id) {
        mascotaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Listar las mascotas de un propietario", description = "Un CLIENTE solo puede ver las suyas.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de mascotas del propietario")})
    @GetMapping("/propietario/{propietarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Mascota>>> listarMascotasPorPropietario(
            @Parameter(description = "Id del propietario", example = "5") @PathVariable Long propietarioId) {
        return ResponseEntity.ok(coleccion(mascotaService.listarPorPropietario(propietarioId),
                linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(propietarioId)).withSelfRel()));
    }

    private CollectionModel<EntityModel<Mascota>> coleccion(List<Mascota> mascotas, org.springframework.hateoas.Link self) {
        return CollectionModel.of(mascotas.stream().map(assembler::toModel).toList(), self);
    }
}
