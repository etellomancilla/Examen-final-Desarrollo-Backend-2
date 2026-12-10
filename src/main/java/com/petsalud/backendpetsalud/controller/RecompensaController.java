package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.CanjeRequest;
import com.petsalud.backendpetsalud.dto.SaldoPuntos;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.RecompensaModelAssembler;
import com.petsalud.backendpetsalud.security.ControlAccesoPropietario;
import com.petsalud.backendpetsalud.service.RecompensaService;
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
@RequestMapping("/api/recompensas")
@Tag(name = "Recompensas", description = "Programa de puntos: acumulación por compras o bonificaciones, saldo y canje")
public class RecompensaController {

    @Autowired
    private RecompensaService recompensaService;

    @Autowired
    private ControlAccesoPropietario controlAcceso;

    @Autowired
    private RecompensaModelAssembler assembler;

    @Operation(operationId = "listarRecompensas", summary = "Listar todos los movimientos de puntos", description = "Solo ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de movimientos con enlaces HATEOAS")})
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> listarTodas() {
        return ResponseEntity.ok(coleccion(recompensaService.listarTodas(),
                linkTo(methodOn(RecompensaController.class).listarTodas()).withSelfRel()));
    }

    @Operation(summary = "Bonificar puntos a un cliente", description = "Suma puntos de forma manual. Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Puntos agregados; la cabecera Location apunta al movimiento"),
            @ApiResponse(responseCode = "400", description = "Los puntos deben ser mayores a 0"),
            @ApiResponse(responseCode = "404", description = "El cliente no existe")
    })
    @PostMapping("/usuario/{usuarioId}")
    public ResponseEntity<EntityModel<Recompensa>> agregarRecompensa(
            @Parameter(description = "Identificador del cliente", example = "2") @PathVariable Long usuarioId,
            @RequestBody Recompensa recompensa) {
        EntityModel<Recompensa> modelo = assembler.toModel(recompensaService.agregarRecompensa(usuarioId, recompensa));
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Canjear puntos",
            description = "Descuenta puntos del saldo del cliente. Un CLIENTE solo puede canjear sus propios puntos.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Canje registrado"),
            @ApiResponse(responseCode = "400", description = "Los puntos deben ser mayores a 0"),
            @ApiResponse(responseCode = "404", description = "El cliente no existe"),
            @ApiResponse(responseCode = "409", description = "Saldo de puntos insuficiente")
    })
    @PostMapping("/usuario/{usuarioId}/canje")
    public ResponseEntity<EntityModel<Recompensa>> canjearPuntos(
            @Parameter(description = "Identificador del cliente", example = "2") @PathVariable Long usuarioId,
            @RequestBody CanjeRequest solicitud,
            @Parameter(hidden = true) Authentication autenticacion) {
        controlAcceso.verificarAccesoAUsuario(usuarioId, autenticacion);
        int puntos = solicitud.puntos() == null ? 0 : solicitud.puntos();
        EntityModel<Recompensa> modelo = assembler.toModel(
                recompensaService.canjearPuntos(usuarioId, puntos, solicitud.descripcion()));
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Consultar el saldo de puntos de un cliente",
            description = "Devuelve puntos acumulados, canjeados y disponibles. Incluye el enlace 'canjear' si hay saldo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Saldo del cliente"),
            @ApiResponse(responseCode = "404", description = "El cliente no existe")
    })
    @GetMapping("/usuario/{usuarioId}/saldo")
    public ResponseEntity<EntityModel<SaldoPuntos>> consultarSaldo(
            @Parameter(description = "Identificador del cliente", example = "2") @PathVariable Long usuarioId,
            @Parameter(hidden = true) Authentication autenticacion) {
        controlAcceso.verificarAccesoAUsuario(usuarioId, autenticacion);
        return ResponseEntity.ok(assembler.toModel(recompensaService.consultarSaldo(usuarioId)));
    }

    @Operation(summary = "Obtener un movimiento de puntos por id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Movimiento encontrado"),
            @ApiResponse(responseCode = "404", description = "No existe un movimiento con ese id")
    })
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Recompensa>> obtenerRecompensaPorId(
            @Parameter(description = "Identificador del movimiento", example = "12") @PathVariable Long id) {
        Recompensa recompensa = recompensaService.obtenerRecompensaPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Recompensa no encontrada"));
        return ResponseEntity.ok(assembler.toModel(recompensa));
    }

    @Operation(summary = "Listar los movimientos de puntos de un cliente", description = "Un CLIENTE solo puede ver los suyos.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de movimientos del cliente")})
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> listarRecompensasPorUsuario(
            @Parameter(description = "Identificador del cliente", example = "2") @PathVariable Long usuarioId,
            @Parameter(hidden = true) Authentication autenticacion) {
        controlAcceso.verificarAccesoAUsuario(usuarioId, autenticacion);
        CollectionModel<EntityModel<Recompensa>> modelo = coleccion(recompensaService.listarRecompensasPorUsuario(usuarioId),
                linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId, null)).withSelfRel());
        modelo.add(linkTo(methodOn(RecompensaController.class).consultarSaldo(usuarioId, null)).withRel("saldo"));
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Eliminar un movimiento de puntos", description = "Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Movimiento eliminado"),
            @ApiResponse(responseCode = "404", description = "No existe un movimiento con ese id")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarRecompensa(
            @Parameter(description = "Identificador del movimiento", example = "12") @PathVariable Long id) {
        recompensaService.eliminarRecompensa(id);
        return ResponseEntity.noContent().build();
    }

    private CollectionModel<EntityModel<Recompensa>> coleccion(List<Recompensa> recompensas, Link self) {
        return CollectionModel.of(recompensas.stream().map(assembler::toModel).toList(), self);
    }
}
