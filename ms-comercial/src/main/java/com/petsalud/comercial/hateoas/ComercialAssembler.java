package com.petsalud.comercial.hateoas;

import com.petsalud.comercial.controller.*;
import com.petsalud.comercial.entity.*;
import com.petsalud.common.seguridad.Permisos;
import com.petsalud.common.seguridad.Roles;
import org.springframework.hateoas.EntityModel;
import org.springframework.stereotype.Component;

import static com.petsalud.common.web.EnlacesGateway.enlace;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/** Enlaces del dominio comercial; las acciones dependen del rol y del estado (stock bajo, pedido pendiente). */
@Component
public class ComercialAssembler {

    private static boolean gestionaInventario() {
        return Permisos.tieneAlgunRol(Roles.ENCARGADO_INVENTARIO, Roles.ADMIN);
    }

    public EntityModel<Producto> producto(Producto p) {
        EntityModel<Producto> m = EntityModel.of(p,
                linkTo(methodOn(ProductoController.class).obtenerProducto(p.getId())).withSelfRel(),
                linkTo(methodOn(ProductoController.class).listarProductos(null)).withRel("productos"));
        if (Permisos.usuarioActual().isPresent()) {
            m.add(linkTo(methodOn(InventarioController.class).stockPorSucursal(p.getId())).withRel("stock-por-sucursal"));
        }
        if (Permisos.tieneAlgunRol(Roles.CLIENTE, Roles.RECEPCIONISTA, Roles.ADMIN) && p.isActivo()) {
            m.add(linkTo(methodOn(VentaController.class).registrarVenta(null)).withRel("comprar"));
        }
        if (gestionaInventario()) {
            m.add(linkTo(methodOn(ProductoController.class).actualizarProducto(p.getId(), null)).withRel("actualizar"));
            if (p.isActivo()) {
                m.add(linkTo(methodOn(ProductoController.class).desactivarProducto(p.getId())).withRel("desactivar"));
            }
        }
        return m;
    }

    public EntityModel<Sucursal> sucursal(Sucursal s) {
        EntityModel<Sucursal> m = EntityModel.of(s,
                linkTo(methodOn(SucursalController.class).obtenerSucursal(s.getId())).withSelfRel(),
                linkTo(methodOn(SucursalController.class).listarSucursales()).withRel("sucursales"),
                linkTo(methodOn(ProductoController.class).listarProductos(null)).withRel("productos"));
        if (Permisos.tieneAlgunRol(Roles.ENCARGADO_INVENTARIO, Roles.RECEPCIONISTA, Roles.ADMIN)) {
            m.add(linkTo(methodOn(InventarioController.class).inventarioDeSucursal(s.getId())).withRel("inventario"));
        }
        return m;
    }

    public EntityModel<Inventario> inventario(Inventario i) {
        EntityModel<Inventario> m = EntityModel.of(i,
                linkTo(methodOn(InventarioController.class).obtenerInventario(i.getId())).withSelfRel(),
                linkTo(methodOn(ProductoController.class).obtenerProducto(i.getProducto().getId())).withRel("producto"),
                linkTo(methodOn(SucursalController.class).obtenerSucursal(i.getSucursal().getId())).withRel("sucursal"));
        if (gestionaInventario()) {
            m.add(linkTo(methodOn(InventarioController.class).ajustarStock(i.getId(), null)).withRel("ajustar-stock"));
            m.add(linkTo(methodOn(InventarioController.class).configurarUmbral(i.getId(), null)).withRel("configurar-umbral"));
            if (i.isBajoUmbral()) {
                m.add(linkTo(methodOn(PedidoController.class).listarPedidos(EstadoPedido.PENDIENTE)).withRel("pedidos-pendientes"));
            }
        }
        return m;
    }

    public EntityModel<PedidoProveedor> pedido(PedidoProveedor p) {
        EntityModel<PedidoProveedor> m = EntityModel.of(p,
                linkTo(methodOn(PedidoController.class).obtenerPedido(p.getId())).withSelfRel(),
                linkTo(methodOn(PedidoController.class).listarPedidos(null)).withRel("pedidos"),
                linkTo(methodOn(ProductoController.class).obtenerProducto(p.getProducto().getId())).withRel("producto"),
                linkTo(methodOn(InventarioController.class).inventarioDeSucursal(p.getSucursal().getId())).withRel("inventario-sucursal"));
        if (p.getEstado() == EstadoPedido.PENDIENTE) {
            m.add(linkTo(methodOn(PedidoController.class).recibirPedido(p.getId())).withRel("recibir"));
            m.add(linkTo(methodOn(PedidoController.class).cancelarPedido(p.getId())).withRel("cancelar"));
        }
        return m;
    }

    public EntityModel<Venta> venta(Venta v) {
        EntityModel<Venta> m = EntityModel.of(v,
                linkTo(methodOn(VentaController.class).obtenerVenta(v.getId())).withSelfRel(),
                linkTo(methodOn(VentaController.class).ventasDeCliente(v.getClienteId())).withRel("compras-cliente"),
                linkTo(methodOn(SucursalController.class).obtenerSucursal(v.getSucursal().getId())).withRel("sucursal"),
                enlace("/api/recompensas/usuario/" + v.getClienteId() + "/saldo", "puntos-cliente"));
        if (Permisos.tieneAlgunRol(Roles.RECEPCIONISTA, Roles.ADMIN)) {
            m.add(linkTo(methodOn(VentaController.class).listarVentas()).withRel("ventas"));
        }
        return m;
    }
}
