package com.petsalud.comercial.controller;

import com.petsalud.comercial.dto.AjusteStockRequest;
import com.petsalud.comercial.dto.InventarioRequest;
import com.petsalud.comercial.dto.UmbralRequest;
import com.petsalud.comercial.entity.Inventario;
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
import org.springframework.hateoas.Link;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@Tag(name = "Inventario", description = "Stock por sucursal en tiempo real, alertas y reposición automática")
public class InventarioController {

    private final InventarioService service;
    private final ComercialAssembler assembler;

    public InventarioController(InventarioService service, ComercialAssembler assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @Operation(summary = "Inventario de una sucursal", description = "ENCARGADO_INVENTARIO, RECEPCIONISTA y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Stock de cada producto en la sucursal"),
            @ApiResponse(responseCode = "404", description = "La sucursal no existe")})
    @GetMapping("/api/inventario/sucursal/{sucursalId}")
    public ResponseEntity<CollectionModel<EntityModel<Inventario>>> inventarioDeSucursal(@Parameter(example = "1") @PathVariable Long sucursalId) {
        return ResponseEntity.ok(coleccion(service.deSucursal(sucursalId),
                linkTo(methodOn(InventarioController.class).inventarioDeSucursal(sucursalId)).withSelfRel()));
    }

    @Operation(summary = "Stock de un producto en todas las sucursales", description = "Cualquier usuario autenticado.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Stock por sucursal"),
            @ApiResponse(responseCode = "404", description = "El producto no existe")})
    @GetMapping("/api/inventario/producto/{productoId}")
    public ResponseEntity<CollectionModel<EntityModel<Inventario>>> stockPorSucursal(@Parameter(example = "1") @PathVariable Long productoId) {
        return ResponseEntity.ok(coleccion(service.deProducto(productoId),
                linkTo(methodOn(InventarioController.class).stockPorSucursal(productoId)).withSelfRel()));
    }

    @Operation(summary = "Alertas de stock bajo", description = "Productos bajo el umbral mínimo en cualquier sucursal. ENCARGADO_INVENTARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Registros bajo el umbral")})
    @GetMapping("/api/inventario/alertas")
    public ResponseEntity<CollectionModel<EntityModel<Inventario>>> alertasDeStock() {
        CollectionModel<EntityModel<Inventario>> m = coleccion(service.alertas(),
                linkTo(methodOn(InventarioController.class).alertasDeStock()).withSelfRel());
        m.add(linkTo(methodOn(PedidoController.class).listarPedidos(null)).withRel("pedidos"));
        return ResponseEntity.ok(m);
    }

    @Operation(summary = "Obtener un registro de inventario", description = "ENCARGADO_INVENTARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Registro"),
            @ApiResponse(responseCode = "404", description = "No existe")})
    @GetMapping("/api/inventario/{id}")
    public ResponseEntity<EntityModel<Inventario>> obtenerInventario(@Parameter(example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.inventario(service.obtener(id)));
    }

    @Operation(summary = "Agregar un producto al inventario de una sucursal", description = "ENCARGADO_INVENTARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Creado; si nace bajo el umbral se genera la orden de compra"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "404", description = "Producto o sucursal inexistentes"),
            @ApiResponse(responseCode = "409", description = "Ya existe en esa sucursal")})
    @PostMapping("/api/inventario")
    public ResponseEntity<EntityModel<Inventario>> registrarInventario(@RequestBody InventarioRequest solicitud) {
        EntityModel<Inventario> m = assembler.inventario(service.registrar(solicitud));
        return ResponseEntity.created(m.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(m);
    }

    @Operation(summary = "Ajustar stock", description = "Ingreso (positivo) o merma (negativo) con motivo. Si queda bajo el umbral se genera la orden de compra. "
            + "ENCARGADO_INVENTARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Stock actualizado"),
            @ApiResponse(responseCode = "400", description = "Cantidad 0 o sin motivo"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "La merma supera el stock o hubo una modificación simultánea")})
    @PutMapping("/api/inventario/{id}/ajuste")
    public ResponseEntity<EntityModel<Inventario>> ajustarStock(@Parameter(example = "1") @PathVariable Long id,
                                                                @RequestBody AjusteStockRequest solicitud) {
        return ResponseEntity.ok(assembler.inventario(service.ajustar(id, solicitud)));
    }

    @Operation(summary = "Configurar umbral de reposición", description = "ENCARGADO_INVENTARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Umbral actualizado"),
            @ApiResponse(responseCode = "400", description = "Valores negativos"),
            @ApiResponse(responseCode = "404", description = "No existe")})
    @PutMapping("/api/inventario/{id}/umbral")
    public ResponseEntity<EntityModel<Inventario>> configurarUmbral(@Parameter(example = "1") @PathVariable Long id,
                                                                    @RequestBody UmbralRequest solicitud) {
        return ResponseEntity.ok(assembler.inventario(service.configurarUmbral(id, solicitud)));
    }

    private CollectionModel<EntityModel<Inventario>> coleccion(List<Inventario> lista, Link self) {
        return CollectionModel.of(lista.stream().map(assembler::inventario).toList(), self);
    }
}
