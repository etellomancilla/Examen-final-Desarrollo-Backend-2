package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.ProductoController;
import com.petsalud.backendpetsalud.entity.Producto;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/** Enlaces de un producto: self, misma-categoria y la colección de productos. */
@Component
public class ProductoModelAssembler implements RepresentationModelAssembler<Producto, EntityModel<Producto>> {

    @Override
    public EntityModel<Producto> toModel(Producto producto) {
        EntityModel<Producto> modelo = EntityModel.of(producto,
                linkTo(methodOn(ProductoController.class).obtenerProductoPorId(producto.getId())).withSelfRel());
        if (producto.getCategoria() != null) {
            modelo.add(linkTo(methodOn(ProductoController.class).listarProductosPorCategoria(producto.getCategoria()))
                    .withRel("misma-categoria"));
        }
        modelo.add(linkTo(methodOn(ProductoController.class).listarProductos()).withRel("productos"));
        return modelo;
    }
}
