package com.petsalud.comercial.service;

import com.petsalud.comercial.dto.AjusteStockRequest;
import com.petsalud.comercial.dto.InventarioRequest;
import com.petsalud.comercial.dto.PedidoRequest;
import com.petsalud.comercial.dto.UmbralRequest;
import com.petsalud.comercial.entity.*;
import com.petsalud.comercial.repository.InventarioRepository;
import com.petsalud.comercial.repository.PedidoProveedorRepository;
import com.petsalud.common.web.RecursoNoEncontradoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Stock por sucursal en tiempo real y reposición automática: cada vez que el stock baja del umbral
 * se genera una orden de compra al proveedor (si no hay otra pendiente para ese producto y sucursal).
 */
@Service
public class InventarioService {

    private static final Logger log = LoggerFactory.getLogger(InventarioService.class);

    private final InventarioRepository inventarios;
    private final PedidoProveedorRepository pedidos;
    private final CatalogoService catalogo;
    private final Clock reloj;

    public InventarioService(InventarioRepository inventarios, PedidoProveedorRepository pedidos, CatalogoService catalogo, Clock reloj) {
        this.inventarios = inventarios;
        this.pedidos = pedidos;
        this.catalogo = catalogo;
        this.reloj = reloj;
    }

    public Inventario obtener(Long id) {
        return inventarios.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Registro de inventario no encontrado"));
    }

    public List<Inventario> deSucursal(Long sucursalId) {
        catalogo.sucursal(sucursalId);
        return inventarios.findBySucursal_IdOrderByProducto_Nombre(sucursalId);
    }

    public List<Inventario> deProducto(Long productoId) {
        catalogo.producto(productoId);
        return inventarios.findByProducto_IdOrderBySucursal_Id(productoId);
    }

    public List<Inventario> alertas() {
        return inventarios.bajoUmbral();
    }

    @Transactional
    public Inventario registrar(InventarioRequest r) {
        if (r.productoId() == null || r.sucursalId() == null) {
            throw new IllegalArgumentException("productoId y sucursalId son obligatorios");
        }
        validarNoNegativos(r.stock(), r.umbralMinimo(), r.cantidadReposicion());
        if (inventarios.findByProducto_IdAndSucursal_Id(r.productoId(), r.sucursalId()).isPresent()) {
            throw new IllegalStateException("El producto ya está en el inventario de esa sucursal");
        }
        Inventario i = inventarios.save(Inventario.builder().producto(catalogo.producto(r.productoId()))
                .sucursal(catalogo.sucursal(r.sucursalId())).stock(r.stock()).umbralMinimo(r.umbralMinimo())
                .cantidadReposicion(r.cantidadReposicion()).build());
        verificarReposicion(i);
        return i;
    }

    @Transactional
    public Inventario ajustar(Long id, AjusteStockRequest r) {
        if (r.cantidad() == 0) {
            throw new IllegalArgumentException("La cantidad del ajuste no puede ser 0");
        }
        if (r.motivo() == null || r.motivo().isBlank()) {
            throw new IllegalArgumentException("El motivo del ajuste es obligatorio");
        }
        Inventario i = obtener(id);
        if (r.cantidad() > 0) {
            i.reponer(r.cantidad());
        } else {
            i.descontar(-r.cantidad());
        }
        log.info("Ajuste de stock {} en inventario {}: {}", r.cantidad(), id, r.motivo());
        Inventario guardado = inventarios.save(i);
        verificarReposicion(guardado);
        return guardado;
    }

    @Transactional
    public Inventario configurarUmbral(Long id, UmbralRequest r) {
        validarNoNegativos(0, r.umbralMinimo(), r.cantidadReposicion());
        Inventario i = obtener(id);
        i.setUmbralMinimo(r.umbralMinimo());
        i.setCantidadReposicion(r.cantidadReposicion());
        Inventario guardado = inventarios.save(i);
        verificarReposicion(guardado);
        return guardado;
    }

    /** Genera la orden de compra automática si el stock quedó bajo el umbral. Devuelve el pedido creado, si hubo. */
    @Transactional
    public Optional<PedidoProveedor> verificarReposicion(Inventario i) {
        if (!i.isBajoUmbral() || i.getCantidadReposicion() <= 0
                || pedidos.existsByProducto_IdAndSucursal_IdAndEstado(i.getProducto().getId(), i.getSucursal().getId(), EstadoPedido.PENDIENTE)) {
            return Optional.empty();
        }
        PedidoProveedor pedido = pedidos.save(PedidoProveedor.builder().producto(i.getProducto()).sucursal(i.getSucursal())
                .proveedor(i.getProducto().getProveedor()).cantidad(i.getCantidadReposicion()).automatico(true)
                .fechaCreacion(LocalDateTime.now(reloj)).build());
        log.info("Orden de compra automática #{}: {} x{} para {}", pedido.getId(), i.getProducto().getNombre(),
                pedido.getCantidad(), i.getSucursal().getNombre());
        return Optional.of(pedido);
    }

    // ===== Pedidos a proveedores =====

    public List<PedidoProveedor> pedidos(EstadoPedido estado) {
        return estado == null ? pedidos.findAllByOrderByFechaCreacionDesc() : pedidos.findByEstadoOrderByFechaCreacionDesc(estado);
    }

    public PedidoProveedor pedido(Long id) {
        return pedidos.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado"));
    }

    @Transactional
    public PedidoProveedor crearPedido(PedidoRequest r) {
        if (r.productoId() == null || r.sucursalId() == null || r.cantidad() <= 0) {
            throw new IllegalArgumentException("productoId, sucursalId y una cantidad mayor a 0 son obligatorios");
        }
        Producto producto = catalogo.producto(r.productoId());
        return pedidos.save(PedidoProveedor.builder().producto(producto).sucursal(catalogo.sucursal(r.sucursalId()))
                .proveedor(producto.getProveedor()).cantidad(r.cantidad()).automatico(false).fechaCreacion(LocalDateTime.now(reloj)).build());
    }

    /** Al recibir el pedido se suma la mercadería al stock de la sucursal. */
    @Transactional
    public PedidoProveedor recibir(Long id) {
        PedidoProveedor p = pedido(id);
        p.marcarRecibido(LocalDateTime.now(reloj));
        Inventario i = inventarios.findByProducto_IdAndSucursal_Id(p.getProducto().getId(), p.getSucursal().getId())
                .orElseGet(() -> Inventario.builder().producto(p.getProducto()).sucursal(p.getSucursal()).build());
        i.reponer(p.getCantidad());
        inventarios.save(i);
        return pedidos.save(p);
    }

    @Transactional
    public PedidoProveedor cancelarPedido(Long id) {
        PedidoProveedor p = pedido(id);
        p.cancelar();
        return pedidos.save(p);
    }

    private static void validarNoNegativos(int stock, int umbral, int reposicion) {
        if (stock < 0 || umbral < 0 || reposicion < 0) {
            throw new IllegalArgumentException("Stock, umbral y cantidad de reposición no pueden ser negativos");
        }
    }
}
