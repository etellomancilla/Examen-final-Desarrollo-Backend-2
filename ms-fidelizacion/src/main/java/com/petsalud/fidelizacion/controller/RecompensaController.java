package com.petsalud.fidelizacion.controller;

import com.petsalud.common.seguridad.Permisos;
import com.petsalud.fidelizacion.dto.BonificacionRequest;
import com.petsalud.fidelizacion.dto.CanjeRequest;
import com.petsalud.fidelizacion.dto.SaldoPuntos;
import com.petsalud.fidelizacion.entity.Recompensa;
import com.petsalud.fidelizacion.hateoas.FidelizacionAssembler;
import com.petsalud.fidelizacion.service.RecompensaService;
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
@RequestMapping("/api/recompensas")
@Tag(name = "Recompensas", description = "Programa de puntos: acumulación por compras y servicios, saldo, canje y bonificaciones")
public class RecompensaController {

    private final RecompensaService service;
    private final FidelizacionAssembler assembler;

    public RecompensaController(RecompensaService service, FidelizacionAssembler assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @Operation(operationId = "listarRecompensas", summary = "Listar todos los movimientos de puntos", description = "Solo ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de movimientos")})
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> listarTodos() {
        return ResponseEntity.ok(CollectionModel.of(service.todos().stream().map(assembler::recompensa).toList(),
                linkTo(methodOn(RecompensaController.class).listarTodos()).withSelfRel()));
    }

    @Operation(summary = "Obtener un movimiento de puntos")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Movimiento, con enlace a la venta o cita que lo originó"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Recompensa>> obtenerMovimiento(@Parameter(example = "1") @PathVariable Long id) {
        Recompensa r = service.obtener(id);
        Permisos.verificarAccesoAUsuario(r.getUsuarioId());
        return ResponseEntity.ok(assembler.recompensa(r));
    }

    @Operation(summary = "Ver los movimientos de puntos de un cliente", description = "Un CLIENTE solo ve los suyos.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Movimientos del cliente, del más reciente al más antiguo")})
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> movimientos(@Parameter(example = "5") @PathVariable Long usuarioId) {
        Permisos.verificarAccesoAUsuario(usuarioId);
        return ResponseEntity.ok(CollectionModel.of(service.movimientos(usuarioId).stream().map(assembler::recompensa).toList(),
                linkTo(methodOn(RecompensaController.class).movimientos(usuarioId)).withSelfRel(),
                linkTo(methodOn(RecompensaController.class).saldo(usuarioId)).withRel("saldo")));
    }

    @Operation(summary = "Consultar el saldo de puntos", description = "Incluye la acción 'canjear' si hay puntos disponibles.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Saldo del cliente")})
    @GetMapping("/usuario/{usuarioId}/saldo")
    public ResponseEntity<EntityModel<SaldoPuntos>> saldo(@Parameter(example = "5") @PathVariable Long usuarioId) {
        Permisos.verificarAccesoAUsuario(usuarioId);
        return ResponseEntity.ok(assembler.saldo(service.saldo(usuarioId)));
    }

    @Operation(summary = "Canjear puntos", description = "Descuenta puntos del saldo. Un CLIENTE solo canjea los suyos.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Canje registrado"),
            @ApiResponse(responseCode = "400", description = "Los puntos deben ser mayores a 0"),
            @ApiResponse(responseCode = "409", description = "Saldo insuficiente")
    })
    @PostMapping("/usuario/{usuarioId}/canje")
    public ResponseEntity<EntityModel<Recompensa>> canjear(@Parameter(example = "5") @PathVariable Long usuarioId,
                                                           @RequestBody CanjeRequest solicitud) {
        Permisos.verificarAccesoAUsuario(usuarioId);
        return creado(assembler.recompensa(service.canjear(usuarioId, solicitud.puntos(), solicitud.descripcion())));
    }

    @Operation(summary = "Bonificar puntos a un cliente", description = "Solo ADMIN. Valida en ms-usuarios que el cliente esté activo.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Puntos agregados"),
            @ApiResponse(responseCode = "400", description = "Puntos inválidos o cliente inactivo"),
            @ApiResponse(responseCode = "404", description = "El cliente no existe"),
            @ApiResponse(responseCode = "503", description = "ms-usuarios no disponible")
    })
    @PostMapping("/usuario/{usuarioId}/bonificacion")
    public ResponseEntity<EntityModel<Recompensa>> bonificar(@Parameter(example = "5") @PathVariable Long usuarioId,
                                                             @RequestBody BonificacionRequest solicitud) {
        return creado(assembler.recompensa(service.bonificar(usuarioId, solicitud.puntos(), solicitud.descripcion())));
    }

    private ResponseEntity<EntityModel<Recompensa>> creado(EntityModel<Recompensa> m) {
        return ResponseEntity.created(URI.create(m.getRequiredLink("self").getHref())).body(m);
    }
}
