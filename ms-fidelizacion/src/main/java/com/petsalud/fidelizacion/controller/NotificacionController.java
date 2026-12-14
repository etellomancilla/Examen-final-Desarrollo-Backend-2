package com.petsalud.fidelizacion.controller;

import com.petsalud.fidelizacion.dto.NotificacionRequest;
import com.petsalud.fidelizacion.entity.Campania;
import com.petsalud.fidelizacion.entity.Notificacion;
import com.petsalud.fidelizacion.hateoas.FidelizacionAssembler;
import com.petsalud.fidelizacion.service.NotificacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/notificaciones")
@Tag(name = "Notificaciones", description = "Recordatorios de salud y citas, promociones, campañas de adopción y eventos")
public class NotificacionController {

    private final NotificacionService service;
    private final FidelizacionAssembler assembler;

    public NotificacionController(NotificacionService service, FidelizacionAssembler assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @Operation(summary = "Ver las notificaciones de un usuario", description = "Un CLIENTE solo ve las suyas. Con noLeidas=true filtra las pendientes.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Notificaciones del usuario")})
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> deUsuario(
            @Parameter(example = "5") @PathVariable Long usuarioId,
            @Parameter(description = "Solo no leídas", example = "false") @RequestParam(defaultValue = "false") boolean noLeidas) {
        return ResponseEntity.ok(CollectionModel.of(service.deUsuario(usuarioId, noLeidas).stream().map(assembler::notificacion).toList(),
                linkTo(methodOn(NotificacionController.class).deUsuario(usuarioId, noLeidas)).withSelfRel()));
    }

    @Operation(summary = "Obtener una notificación")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificación; incluye 'marcar-leida' si está pendiente"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Notificacion>> obtenerNotificacion(@Parameter(example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.notificacion(service.obtener(id)));
    }

    @Operation(summary = "Marcar una notificación como leída", description = "Un CLIENTE solo puede marcar las suyas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificación marcada"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @PutMapping("/{id}/leida")
    public ResponseEntity<EntityModel<Notificacion>> marcarLeida(@Parameter(example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.notificacion(service.marcarLeida(id)));
    }

    @Operation(summary = "Enviar una notificación a un usuario", description = "Recepción, veterinarios o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Notificación enviada"),
            @ApiResponse(responseCode = "400", description = "Falta el tipo o el título")
    })
    @PostMapping("/usuario/{usuarioId}")
    public ResponseEntity<EntityModel<Notificacion>> enviar(@Parameter(example = "5") @PathVariable Long usuarioId,
                                                            @RequestBody NotificacionRequest solicitud) {
        EntityModel<Notificacion> m = assembler.notificacion(service.enviar(usuarioId, solicitud.tipo(), solicitud.titulo(), solicitud.mensaje()));
        return ResponseEntity.created(URI.create(m.getRequiredLink("self").getHref())).body(m);
    }

    @Operation(summary = "Eliminar una notificación", description = "Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Eliminada"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarNotificacion(@Parameter(example = "1") @PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Lanzar una campaña", description = "Solo ADMIN. Envía la notificación a todos los clientes activos; "
            + "las promociones, campañas de adopción y eventos solo llegan a quienes aceptan recibirlas.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Campaña enviada, con el número de destinatarios"),
            @ApiResponse(responseCode = "400", description = "Falta el tipo o el título"),
            @ApiResponse(responseCode = "503", description = "ms-usuarios no disponible")
    })
    @PostMapping("/campanias")
    public ResponseEntity<EntityModel<Campania>> lanzarCampania(@RequestBody NotificacionRequest solicitud) {
        Campania c = service.crearCampania(solicitud.tipo(), solicitud.titulo(), solicitud.mensaje());
        return ResponseEntity.created(URI.create(linkTo(methodOn(NotificacionController.class).listarCampanias()).toUri() + "/" + c.getId()))
                .body(assembler.campania(c));
    }

    @Operation(summary = "Listar campañas enviadas", description = "Solo ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Campañas")})
    @GetMapping("/campanias")
    public ResponseEntity<CollectionModel<EntityModel<Campania>>> listarCampanias() {
        return ResponseEntity.ok(CollectionModel.of(service.campanias().stream().map(assembler::campania).toList(),
                linkTo(methodOn(NotificacionController.class).listarCampanias()).withSelfRel()));
    }
}
