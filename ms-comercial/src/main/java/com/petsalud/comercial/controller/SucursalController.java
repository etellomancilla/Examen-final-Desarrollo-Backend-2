package com.petsalud.comercial.controller;

import com.petsalud.comercial.entity.Sucursal;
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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@Tag(name = "Sucursales", description = "Sucursales de la Región Metropolitana y Valparaíso")
public class SucursalController {

    private final CatalogoService catalogo;
    private final ComercialAssembler assembler;

    public SucursalController(CatalogoService catalogo, ComercialAssembler assembler) {
        this.catalogo = catalogo;
        this.assembler = assembler;
    }

    @Operation(summary = "Listar sucursales", description = "Público.")
    @SecurityRequirements
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Sucursales")})
    @GetMapping("/api/sucursales")
    public ResponseEntity<CollectionModel<EntityModel<Sucursal>>> listarSucursales() {
        return ResponseEntity.ok(CollectionModel.of(catalogo.sucursales().stream().map(assembler::sucursal).toList(),
                linkTo(methodOn(SucursalController.class).listarSucursales()).withSelfRel()));
    }

    @Operation(summary = "Obtener una sucursal", description = "Público. El personal ve además el enlace a su inventario.")
    @SecurityRequirements
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Sucursal"),
            @ApiResponse(responseCode = "404", description = "No existe")})
    @GetMapping("/api/sucursales/{id}")
    public ResponseEntity<EntityModel<Sucursal>> obtenerSucursal(@Parameter(example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.sucursal(catalogo.sucursal(id)));
    }
}
