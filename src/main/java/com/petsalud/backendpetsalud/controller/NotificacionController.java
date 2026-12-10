package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.NotificacionModelAssembler;
import com.petsalud.backendpetsalud.security.ControlAccesoPropietario;
import com.petsalud.backendpetsalud.service.NotificacionService;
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
@RequestMapping("/api/notificaciones")
@Tag(name = "Notificaciones", description = "Recordatorios de citas, promociones y eventos para los clientes")
public class NotificacionController {

    @Autowired
    private NotificacionService notificacionService;

    @Autowired
    private ControlAccesoPropietario controlAcceso;

    @Autowired
    private NotificacionModelAssembler assembler;

    @Operation(summary = "Enviar una notificación a un usuario", description = "Solo ADMIN. Se crea como no leída.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Notificación enviada"),
            @ApiResponse(responseCode = "404", description = "El usuario no existe")
    })
    @PostMapping("/usuario/{usuarioId}")
    public ResponseEntity<EntityModel<Notificacion>> enviarNotificacion(
            @Parameter(description = "Identificador del destinatario", example = "2") @PathVariable Long usuarioId,
            @RequestBody Notificacion notificacion) {
        EntityModel<Notificacion> modelo = assembler.toModel(notificacionService.enviarNotificacion(usuarioId, notificacion));
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Obtener una notificación por id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificación encontrada"),
            @ApiResponse(responseCode = "404", description = "No existe una notificación con ese id")
    })
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Notificacion>> obtenerNotificacionPorId(
            @Parameter(description = "Identificador de la notificación", example = "4") @PathVariable Long id) {
        Notificacion notificacion = notificacionService.obtenerNotificacionPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Notificación no encontrada"));
        return ResponseEntity.ok(assembler.toModel(notificacion));
    }

    @Operation(summary = "Listar las notificaciones de un usuario", description = "Un CLIENTE solo puede ver las suyas.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de notificaciones")})
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> listarNotificacionesPorUsuario(
            @Parameter(description = "Identificador del usuario", example = "2") @PathVariable Long usuarioId,
            @Parameter(hidden = true) Authentication autenticacion) {
        controlAcceso.verificarAccesoAUsuario(usuarioId, autenticacion);
        return ResponseEntity.ok(coleccion(notificacionService.listarNotificacionesPorUsuario(usuarioId),
                linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(usuarioId, null)).withSelfRel()));
    }

    @Operation(summary = "Listar las notificaciones no leídas de un usuario", description = "Un CLIENTE solo puede ver las suyas.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de notificaciones no leídas")})
    @GetMapping("/usuario/{usuarioId}/no-leidas")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> listarNotificacionesNoLeidas(
            @Parameter(description = "Identificador del usuario", example = "2") @PathVariable Long usuarioId,
            @Parameter(hidden = true) Authentication autenticacion) {
        controlAcceso.verificarAccesoAUsuario(usuarioId, autenticacion);
        return ResponseEntity.ok(coleccion(notificacionService.listarNotificacionesNoLeidas(usuarioId),
                linkTo(methodOn(NotificacionController.class).listarNotificacionesNoLeidas(usuarioId, null)).withSelfRel()));
    }

    @Operation(summary = "Marcar una notificación como leída")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Notificación marcada como leída")})
    @PutMapping("/{id}/leida")
    public ResponseEntity<Void> marcarComoLeida(
            @Parameter(description = "Identificador de la notificación", example = "4") @PathVariable Long id) {
        notificacionService.marcarComoLeida(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Eliminar una notificación", description = "Solo ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Notificación eliminada")})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarNotificacion(
            @Parameter(description = "Identificador de la notificación", example = "4") @PathVariable Long id) {
        notificacionService.eliminarNotificacion(id);
        return ResponseEntity.noContent().build();
    }

    private CollectionModel<EntityModel<Notificacion>> coleccion(List<Notificacion> notificaciones, Link self) {
        return CollectionModel.of(notificaciones.stream().map(assembler::toModel).toList(), self);
    }
}
