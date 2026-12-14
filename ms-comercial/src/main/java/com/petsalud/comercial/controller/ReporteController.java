package com.petsalud.comercial.controller;

import com.petsalud.comercial.dto.reportes.ProductoVendido;
import com.petsalud.comercial.dto.reportes.VentasPorCategoria;
import com.petsalud.comercial.dto.reportes.VentasPorMes;
import com.petsalud.comercial.dto.reportes.VentasPorSucursal;
import com.petsalud.comercial.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.CollectionModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static com.petsalud.common.web.EnlacesGateway.enlace;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@Tag(name = "Reportes comerciales", description = "Productos más demandados y tendencias de compra")
public class ReporteController {

    private final ReporteService service;

    public ReporteController(ReporteService service) {
        this.service = service;
    }

    @Operation(summary = "Productos más vendidos", description = "Ranking por unidades vendidas. ENCARGADO_INVENTARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Ranking"),
            @ApiResponse(responseCode = "400", description = "Límite fuera de rango (1 a 50)")})
    @GetMapping("/api/reportes/productos-mas-vendidos")
    public ResponseEntity<CollectionModel<ProductoVendido>> productosMasVendidos(
            @Parameter(example = "5") @RequestParam(defaultValue = "10") int limite) {
        return ResponseEntity.ok(CollectionModel.of(service.productosMasVendidos(limite),
                linkTo(methodOn(ReporteController.class).productosMasVendidos(limite)).withSelfRel(),
                linkTo(methodOn(ReporteController.class).ventasPorCategoria()).withRel("ventas-por-categoria"),
                enlace("/api/reportes/servicios-mas-solicitados", "servicios-mas-solicitados")));
    }

    @Operation(summary = "Tendencia de ventas por mes", description = "Cantidad de ventas y monto por mes. Solo ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Serie mensual")})
    @GetMapping("/api/reportes/ventas-por-mes")
    public ResponseEntity<CollectionModel<VentasPorMes>> ventasPorMes() {
        return ResponseEntity.ok(CollectionModel.of(service.ventasPorMes(),
                linkTo(methodOn(ReporteController.class).ventasPorMes()).withSelfRel(),
                linkTo(methodOn(ReporteController.class).ventasPorSucursal()).withRel("ventas-por-sucursal")));
    }

    @Operation(summary = "Ventas por sucursal", description = "Solo ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Ventas y monto por sucursal")})
    @GetMapping("/api/reportes/ventas-por-sucursal")
    public ResponseEntity<CollectionModel<VentasPorSucursal>> ventasPorSucursal() {
        return ResponseEntity.ok(CollectionModel.of(service.ventasPorSucursal(),
                linkTo(methodOn(ReporteController.class).ventasPorSucursal()).withSelfRel(),
                linkTo(methodOn(ReporteController.class).ventasPorMes()).withRel("ventas-por-mes")));
    }

    @Operation(summary = "Ventas por categoría", description = "Medicamentos, accesorios y alimentos. Solo ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Unidades y monto por categoría")})
    @GetMapping("/api/reportes/ventas-por-categoria")
    public ResponseEntity<CollectionModel<VentasPorCategoria>> ventasPorCategoria() {
        return ResponseEntity.ok(CollectionModel.of(service.ventasPorCategoria(),
                linkTo(methodOn(ReporteController.class).ventasPorCategoria()).withSelfRel(),
                linkTo(methodOn(ReporteController.class).productosMasVendidos(10)).withRel("productos-mas-vendidos")));
    }
}
