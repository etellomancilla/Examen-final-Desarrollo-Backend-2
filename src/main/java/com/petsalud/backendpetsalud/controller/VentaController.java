package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.config.EjemplosOpenApi;
import com.petsalud.backendpetsalud.dto.VentaRequest;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.VentaModelAssembler;
import com.petsalud.backendpetsalud.security.ControlAccesoPropietario;
import com.petsalud.backendpetsalud.service.VentaService;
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
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/ventas")
@Tag(name = "Ventas", description = "Registro de ventas de productos, con descuento de stock y acumulación de puntos")
public class VentaController {

    @Autowired
    private VentaService ventaService;

    @Autowired
    private ControlAccesoPropietario controlAcceso;

    @Autowired
    private VentaModelAssembler assembler;

    @Operation(summary = "Listar todas las ventas", description = "Solo ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de ventas con enlaces HATEOAS")})
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Venta>>> listarTodasLasVentas() {
        return ResponseEntity.ok(coleccion(ventaService.listarTodasLasVentas(),
                linkTo(methodOn(VentaController.class).listarTodasLasVentas()).withSelfRel()));
    }

    @Operation(summary = "Registrar una venta",
            description = "Valida el stock de todos los productos antes de descontar (la venta es atómica), calcula el total "
                    + "y suma 1 punto de recompensa por cada $1.000. Un CLIENTE solo puede comprar a su nombre.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Venta registrada; la cabecera Location apunta al nuevo recurso",
                    content = @Content(mediaType = "application/hal+json",
                            schema = @Schema(ref = "#/components/schemas/EntityModelVenta"),
                            examples = @ExampleObject(name = "Venta registrada", value = EjemplosOpenApi.VENTA))),
            @ApiResponse(responseCode = "400", description = "Falta el cliente o la lista de productos está vacía"),
            @ApiResponse(responseCode = "404", description = "El cliente o algún producto no existe"),
            @ApiResponse(responseCode = "409", description = "Algún producto no tiene stock suficiente")
    })
    @PostMapping
    public ResponseEntity<EntityModel<Venta>> realizarVenta(@RequestBody VentaRequest solicitud,
                                                            @Parameter(hidden = true) Authentication autenticacion) {
        solicitud.validar();
        controlAcceso.verificarAccesoAUsuario(solicitud.usuarioId(), autenticacion);
        Venta venta = ventaService.realizarVenta(solicitud.usuarioId(), solicitud.productosIds());
        EntityModel<Venta> modelo = assembler.toModel(venta);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Obtener una venta por id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta encontrada",
                    content = @Content(mediaType = "application/hal+json",
                            schema = @Schema(ref = "#/components/schemas/EntityModelVenta"),
                            examples = @ExampleObject(name = "Venta", value = EjemplosOpenApi.VENTA))),
            @ApiResponse(responseCode = "404", description = "No existe una venta con ese id")
    })
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Venta>> obtenerVentaPorId(
            @Parameter(description = "Identificador de la venta", example = "50") @PathVariable Long id) {
        Venta venta = ventaService.obtenerVentaPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Venta no encontrada"));
        return ResponseEntity.ok(assembler.toModel(venta));
    }

    @Operation(summary = "Listar las compras de un cliente", description = "Un CLIENTE solo puede ver sus propias compras.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de ventas del cliente")})
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Venta>>> listarVentasPorUsuario(
            @Parameter(description = "Identificador del cliente", example = "2") @PathVariable Long usuarioId,
            @Parameter(hidden = true) Authentication autenticacion) {
        controlAcceso.verificarAccesoAUsuario(usuarioId, autenticacion);
        return ResponseEntity.ok(coleccion(ventaService.listarVentasPorUsuario(usuarioId),
                linkTo(methodOn(VentaController.class).listarVentasPorUsuario(usuarioId, null)).withSelfRel()));
    }

    private CollectionModel<EntityModel<Venta>> coleccion(List<Venta> ventas, Link self) {
        return CollectionModel.of(ventas.stream().map(assembler::toModel).toList(), self);
    }
}
