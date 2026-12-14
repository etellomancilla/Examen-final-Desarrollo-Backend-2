package com.petsalud.comercial.controller;

import com.petsalud.comercial.dto.PedidoRequest;
import com.petsalud.comercial.entity.EstadoPedido;
import com.petsalud.comercial.entity.PedidoProveedor;
import com.petsalud.comercial.hateoas.ComercialAssembler;
import com.petsalud.comercial.service.InventarioService;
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

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@Tag(name = "Pedidos a proveedores", description = "Órdenes de compra automáticas (stock bajo el umbral) y manuales")
public class PedidoController {

    private final InventarioService service;
    private final ComercialAssembler assembler;

    public PedidoController(InventarioService service, ComercialAssembler assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @Operation(summary = "Listar pedidos", description = "Filtro opcional por estado. ENCARGADO_INVENTARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Pedidos, del más reciente al más antiguo"),
            @ApiResponse(responseCode = "400", description = "Estado inexistente")})
    @GetMapping("/api/pedidos")
    public ResponseEntity<CollectionModel<EntityModel<PedidoProveedor>>> listarPedidos(
            @Parameter(example = "PENDIENTE") @RequestParam(required = false) EstadoPedido estado) {
        return ResponseEntity.ok(CollectionModel.of(service.pedidos(estado).stream().map(assembler::pedido).toList(),
                linkTo(methodOn(PedidoController.class).listarPedidos(estado)).withSelfRel(),
                linkTo(methodOn(InventarioController.class).alertasDeStock()).withRel("alertas-stock")));
    }

    @Operation(summary = "Obtener un pedido", description = "ENCARGADO_INVENTARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Pedido"),
            @ApiResponse(responseCode = "404", description = "No existe")})
    @GetMapping("/api/pedidos/{id}")
    public ResponseEntity<EntityModel<PedidoProveedor>> obtenerPedido(@Parameter(example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.pedido(service.pedido(id)));
    }

    @Operation(summary = "Crear un pedido manual", description = "ENCARGADO_INVENTARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Pedido creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "404", description = "Producto o sucursal inexistentes")})
    @PostMapping("/api/pedidos")
    public ResponseEntity<EntityModel<PedidoProveedor>> crearPedido(@RequestBody PedidoRequest solicitud) {
        EntityModel<PedidoProveedor> m = assembler.pedido(service.crearPedido(solicitud));
        return ResponseEntity.created(m.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(m);
    }

    @Operation(summary = "Registrar la recepción de un pedido", description = "Suma las unidades al stock de la sucursal. ENCARGADO_INVENTARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Pedido recibido y stock actualizado"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "El pedido ya fue recibido o cancelado")})
    @PutMapping("/api/pedidos/{id}/recepcion")
    public ResponseEntity<EntityModel<PedidoProveedor>> recibirPedido(@Parameter(example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.pedido(service.recibir(id)));
    }

    @Operation(summary = "Cancelar un pedido pendiente", description = "ENCARGADO_INVENTARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Pedido cancelado"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "El pedido ya fue recibido o cancelado")})
    @DeleteMapping("/api/pedidos/{id}")
    public ResponseEntity<EntityModel<PedidoProveedor>> cancelarPedido(@Parameter(example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.pedido(service.cancelarPedido(id)));
    }
}
