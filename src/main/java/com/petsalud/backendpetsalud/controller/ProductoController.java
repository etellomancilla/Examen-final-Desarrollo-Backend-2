package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.hateoas.Permisos;
import com.petsalud.backendpetsalud.hateoas.ProductoModelAssembler;
import com.petsalud.backendpetsalud.service.ProductoService;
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
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Catálogo e inventario (categorías: Medicamentos, Accesorios, Alimentos)")
public class ProductoController {

    static final int UMBRAL_STOCK_BAJO = 5;

    @Autowired
    private ProductoService productoService;

    @Autowired
    private ProductoModelAssembler assembler;

    @Operation(summary = "Listar el catálogo de productos",
            description = "Disponible para cualquier usuario autenticado. Para ADMIN incluye el enlace 'stock-bajo'.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de productos con enlaces HATEOAS")})
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductos() {
        CollectionModel<EntityModel<Producto>> modelo = coleccion(productoService.listarProductos(),
                linkTo(methodOn(ProductoController.class).listarProductos()).withSelfRel());
        if (Permisos.esAdmin()) {
            modelo.add(linkTo(methodOn(ProductoController.class).listarProductosConStockBajo(UMBRAL_STOCK_BAJO)).withRel("stock-bajo"));
        }
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Agregar un producto", description = "Solo ADMIN. El nombre no puede repetirse.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Producto creado; la cabecera Location apunta al nuevo recurso"),
            @ApiResponse(responseCode = "400", description = "Ya existe un producto con ese nombre")
    })
    @PostMapping
    public ResponseEntity<EntityModel<Producto>> agregarProducto(@RequestBody Producto producto) {
        EntityModel<Producto> modelo = assembler.toModel(productoService.agregarProducto(producto));
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Obtener un producto por id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "404", description = "No existe un producto con ese id")
    })
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Producto>> obtenerProductoPorId(
            @Parameter(description = "Identificador del producto", example = "1") @PathVariable Long id) {
        Producto producto = productoService.obtenerProductoPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado"));
        return ResponseEntity.ok(assembler.toModel(producto));
    }

    @Operation(summary = "Actualizar un producto", description = "Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado"),
            @ApiResponse(responseCode = "404", description = "No existe un producto con ese id")
    })
    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<Producto>> actualizarProducto(
            @Parameter(description = "Identificador del producto", example = "1") @PathVariable Long id,
            @RequestBody Producto producto) {
        return ResponseEntity.ok(assembler.toModel(productoService.actualizarProducto(id, producto)));
    }

    @Operation(summary = "Eliminar un producto", description = "Solo ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Producto eliminado")})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarProducto(
            @Parameter(description = "Identificador del producto", example = "1") @PathVariable Long id) {
        productoService.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Listar productos de una categoría")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de productos de la categoría")})
    @GetMapping("/categoria")
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosPorCategoria(
            @Parameter(description = "Categoría", example = "Alimentos") @RequestParam String categoria) {
        return ResponseEntity.ok(coleccion(productoService.listarProductosPorCategoria(categoria),
                linkTo(methodOn(ProductoController.class).listarProductosPorCategoria(categoria)).withSelfRel()));
    }

    @Operation(summary = "Alerta de reabastecimiento",
            description = "Productos con stock menor a la cantidad indicada. Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos que requieren reabastecimiento"),
            @ApiResponse(responseCode = "400", description = "Falta el parámetro 'cantidad'")
    })
    @GetMapping("/stock-bajo")
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosConStockBajo(
            @Parameter(description = "Umbral de stock", example = "5") @RequestParam Integer cantidad) {
        return ResponseEntity.ok(coleccion(productoService.listarProductosConStockBajo(cantidad),
                linkTo(methodOn(ProductoController.class).listarProductosConStockBajo(cantidad)).withSelfRel()));
    }

    private CollectionModel<EntityModel<Producto>> coleccion(List<Producto> productos, Link self) {
        return CollectionModel.of(productos.stream().map(assembler::toModel).toList(), self);
    }
}
