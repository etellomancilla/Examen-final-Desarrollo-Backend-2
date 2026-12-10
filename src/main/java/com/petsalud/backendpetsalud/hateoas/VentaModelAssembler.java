package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.ProductoController;
import com.petsalud.backendpetsalud.controller.RecompensaController;
import com.petsalud.backendpetsalud.controller.VentaController;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Venta;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.Objects;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Enlaces de una venta: self, un enlace "producto" por cada producto distinto vendido,
 * ventas-cliente, saldo-puntos del cliente y la colección de ventas (solo ADMIN).
 */
@Component
public class VentaModelAssembler implements RepresentationModelAssembler<Venta, EntityModel<Venta>> {

    @Override
    public EntityModel<Venta> toModel(Venta venta) {
        EntityModel<Venta> modelo = EntityModel.of(venta,
                linkTo(methodOn(VentaController.class).obtenerVentaPorId(venta.getId())).withSelfRel());
        if (venta.getProductos() != null) {
            venta.getProductos().stream()
                    .map(Producto::getId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .forEach(productoId -> modelo.add(
                            linkTo(methodOn(ProductoController.class).obtenerProductoPorId(productoId)).withRel("producto")));
        }
        if (venta.getUsuario() != null && venta.getUsuario().getId() != null) {
            Long clienteId = venta.getUsuario().getId();
            modelo.add(linkTo(methodOn(VentaController.class).listarVentasPorUsuario(clienteId, null)).withRel("ventas-cliente"));
            modelo.add(linkTo(methodOn(RecompensaController.class).consultarSaldo(clienteId, null)).withRel("saldo-puntos"));
        }
        if (Permisos.esAdmin()) {
            modelo.add(linkTo(methodOn(VentaController.class).listarTodasLasVentas()).withRel("ventas"));
        }
        return modelo;
    }
}
