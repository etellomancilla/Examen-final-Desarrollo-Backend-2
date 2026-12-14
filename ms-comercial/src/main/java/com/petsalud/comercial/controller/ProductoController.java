package com.petsalud.comercial.controller;

import com.petsalud.comercial.dto.ProductoRequest;
import com.petsalud.comercial.entity.CategoriaProducto;
import com.petsalud.comercial.entity.Producto;
import com.petsalud.comercial.entity.Proveedor;
import com.petsalud.comercial.hateoas.ComercialAssembler;
import com.petsalud.comercial.service.CatalogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@Tag(name = "Productos", description = "Catálogo de medicamentos, accesorios y alimentos")
public class ProductoController {

    private final CatalogoService catalogo;
    private final ComercialAssembler assembler;

    public ProductoController(CatalogoService catalogo, ComercialAssembler assembler) {
        this.catalogo = catalogo;
        this.assembler = assembler;
    }

    @Operation(summary = "Listar el catálogo", description = "Público. Solo productos activos; filtro opcional por categoría.")
    @SecurityRequirements
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Productos"),
            @ApiResponse(responseCode = "400", description = "Categoría inexistente")})
    @GetMapping("/api/productos")
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductos(
            @Parameter(example = "MEDICAMENTOS") @RequestParam(required = false) CategoriaProducto categoria) {
        return ResponseEntity.ok(CollectionModel.of(catalogo.productos(categoria).stream().map(assembler::producto).toList(),
                linkTo(methodOn(ProductoController.class).listarProductos(categoria)).withSelfRel()));
    }

    @Operation(summary = "Obtener un producto", description = "Público. Con sesión incluye el enlace al stock por sucursal.")
    @SecurityRequirements
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Producto"),
            @ApiResponse(responseCode = "404", description = "No existe")})
    @GetMapping("/api/productos/{id}")
    public ResponseEntity<EntityModel<Producto>> obtenerProducto(@Parameter(example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.producto(catalogo.producto(id)));
    }

    @Operation(summary = "Crear un producto", description = "ENCARGADO_INVENTARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Creado"),
            @ApiResponse(responseCode = "400", description = "Nombre, categoría o precio inválidos"),
            @ApiResponse(responseCode = "404", description = "El proveedor no existe")})
    @PostMapping("/api/productos")
    public ResponseEntity<EntityModel<Producto>> crearProducto(@RequestBody ProductoRequest solicitud) {
        EntityModel<Producto> m = assembler.producto(catalogo.crear(solicitud));
        return ResponseEntity.created(m.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(m);
    }

    @Operation(summary = "Actualizar un producto", description = "ENCARGADO_INVENTARIO y ADMIN. Las ventas anteriores conservan su precio.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "404", description = "No existe")})
    @PutMapping("/api/productos/{id}")
    public ResponseEntity<EntityModel<Producto>> actualizarProducto(@Parameter(example = "1") @PathVariable Long id,
                                                                    @RequestBody ProductoRequest solicitud) {
        return ResponseEntity.ok(assembler.producto(catalogo.actualizar(id, solicitud)));
    }

    @Operation(summary = "Desactivar un producto", description = "ENCARGADO_INVENTARIO y ADMIN. No se borra para no perder el historial de ventas.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Desactivado"),
            @ApiResponse(responseCode = "404", description = "No existe")})
    @DeleteMapping("/api/productos/{id}")
    public ResponseEntity<EntityModel<Producto>> desactivarProducto(@Parameter(example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.producto(catalogo.desactivar(id)));
    }

    @Operation(summary = "Listar proveedores", description = "ENCARGADO_INVENTARIO y ADMIN.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Proveedores")})
    @GetMapping("/api/proveedores")
    public ResponseEntity<CollectionModel<Proveedor>> listarProveedores() {
        return ResponseEntity.ok(CollectionModel.of(catalogo.proveedores(),
                linkTo(methodOn(ProductoController.class).listarProveedores()).withSelfRel(),
                linkTo(methodOn(PedidoController.class).listarPedidos(null)).withRel("pedidos")));
    }
}
