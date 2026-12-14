package com.petsalud.comercial.controller;

import com.petsalud.comercial.dto.VentaRequest;
import com.petsalud.comercial.entity.Venta;
import com.petsalud.comercial.hateoas.ComercialAssembler;
import com.petsalud.comercial.service.VentaService;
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
@Tag(name = "Ventas", description = "Compras de productos con descuento de stock por sucursal y puntos de fidelización")
public class VentaController {

    private final VentaService service;
    private final ComercialAssembler assembler;

    public VentaController(VentaService service, ComercialAssembler assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @Operation(summary = "Listar todas las ventas", description = "RECEPCIONISTA y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Ventas, de la más reciente a la más antigua")})
    @GetMapping("/api/ventas")
    public ResponseEntity<CollectionModel<EntityModel<Venta>>> listarVentas() {
        return ResponseEntity.ok(CollectionModel.of(service.todas().stream().map(assembler::venta).toList(),
                linkTo(methodOn(VentaController.class).listarVentas()).withSelfRel()));
    }

    @Operation(summary = "Registrar una venta",
            description = "Valida el stock de todos los productos en la sucursal antes de descontar (todo o nada). Si el stock queda bajo el umbral "
                    + "se genera la orden de compra al proveedor. Acredita 1 punto por cada $1.000 en ms-fidelizacion. "
                    + "Un CLIENTE compra para sí mismo; RECEPCIONISTA y ADMIN indican el clienteId.")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Venta registrada"),
            @ApiResponse(responseCode = "400", description = "Sin productos, cantidades inválidas o comprador que no es cliente"),
            @ApiResponse(responseCode = "404", description = "Sucursal inexistente o producto que no se vende en esa sucursal"),
            @ApiResponse(responseCode = "409", description = "Stock insuficiente o compra simultánea del mismo stock"),
            @ApiResponse(responseCode = "503", description = "ms-usuarios no disponible para validar al cliente")})
    @PostMapping("/api/ventas")
    public ResponseEntity<EntityModel<Venta>> registrarVenta(@RequestBody VentaRequest solicitud) {
        EntityModel<Venta> m = assembler.venta(service.registrar(solicitud));
        return ResponseEntity.created(m.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(m);
    }

    @Operation(summary = "Obtener una venta", description = "Un CLIENTE solo ve las suyas.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Venta con su detalle"),
            @ApiResponse(responseCode = "404", description = "No existe")})
    @GetMapping("/api/ventas/{id}")
    public ResponseEntity<EntityModel<Venta>> obtenerVenta(@Parameter(example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.venta(service.obtener(id)));
    }

    @Operation(summary = "Compras de un cliente", description = "Un CLIENTE solo ve las suyas.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Ventas del cliente")})
    @GetMapping("/api/ventas/cliente/{clienteId}")
    public ResponseEntity<CollectionModel<EntityModel<Venta>>> ventasDeCliente(@Parameter(example = "5") @PathVariable Long clienteId) {
        return ResponseEntity.ok(CollectionModel.of(service.deCliente(clienteId).stream().map(assembler::venta).toList(),
                linkTo(methodOn(VentaController.class).ventasDeCliente(clienteId)).withSelfRel()));
    }
}
