package com.petsalud.comercial.service;

import com.petsalud.comercial.cliente.FidelizacionCliente;
import com.petsalud.comercial.cliente.UsuariosCliente;
import com.petsalud.comercial.dto.UsuarioResumen;
import com.petsalud.comercial.dto.VentaRequest;
import com.petsalud.comercial.entity.Inventario;
import com.petsalud.comercial.entity.Venta;
import com.petsalud.comercial.entity.VentaDetalle;
import com.petsalud.comercial.repository.InventarioRepository;
import com.petsalud.comercial.repository.VentaRepository;
import com.petsalud.common.seguridad.Permisos;
import com.petsalud.common.seguridad.Roles;
import com.petsalud.common.seguridad.UsuarioAutenticado;
import com.petsalud.common.web.RecursoNoEncontradoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Ventas con integridad: se valida el stock de todos los productos antes de descontar, todo en una transacción,
 * y el inventario tiene control optimista (@Version) para que dos ventas simultáneas no dejen stock negativo.
 * Los puntos se acreditan en ms-fidelizacion después de confirmar la venta; si falla, se reintentan.
 */
@Service
public class VentaService {

    private static final Logger log = LoggerFactory.getLogger(VentaService.class);

    private final VentaRepository ventas;
    private final InventarioRepository inventarios;
    private final InventarioService inventarioService;
    private final CatalogoService catalogo;
    private final UsuariosCliente usuarios;
    private final FidelizacionCliente fidelizacion;
    private final TransactionTemplate transaccion;
    private final Clock reloj;

    public VentaService(VentaRepository ventas, InventarioRepository inventarios, InventarioService inventarioService,
                        CatalogoService catalogo, UsuariosCliente usuarios, FidelizacionCliente fidelizacion,
                        TransactionTemplate transaccion, Clock reloj) {
        this.ventas = ventas;
        this.inventarios = inventarios;
        this.inventarioService = inventarioService;
        this.catalogo = catalogo;
        this.usuarios = usuarios;
        this.fidelizacion = fidelizacion;
        this.transaccion = transaccion;
        this.reloj = reloj;
    }

    public Venta registrar(VentaRequest r) {
        UsuarioAutenticado actual = Permisos.usuarioActual().orElseThrow(() -> new AccessDeniedException("Sin sesión"));
        Long clienteId = resolverCliente(r, actual);
        Map<Long, Integer> cantidades = validarItems(r);
        Venta venta = transaccion.execute(estado -> registrarEnTransaccion(r.sucursalId(), clienteId, actual.id(), cantidades));
        if (acreditarPuntos(venta)) {
            venta = ventas.save(venta);
        }
        return venta;
    }

    /** Un CLIENTE siempre compra para sí mismo; recepción o administración deben indicar un cliente activo. */
    private Long resolverCliente(VentaRequest r, UsuarioAutenticado actual) {
        if (Roles.CLIENTE.equals(actual.rol())) {
            return actual.id();
        }
        if (r.clienteId() == null) {
            throw new IllegalArgumentException("clienteId es obligatorio cuando la venta la registra el personal");
        }
        UsuarioResumen cliente = usuarios.usuario(r.clienteId());
        if (!Roles.CLIENTE.equals(cliente.rol()) || !cliente.activo()) {
            throw new IllegalArgumentException("El comprador debe ser un cliente activo");
        }
        return cliente.id();
    }

    private static Map<Long, Integer> validarItems(VentaRequest r) {
        if (r.sucursalId() == null) {
            throw new IllegalArgumentException("sucursalId es obligatorio");
        }
        if (r.items() == null || r.items().isEmpty()) {
            throw new IllegalArgumentException("La venta debe incluir al menos un producto");
        }
        for (VentaRequest.Item item : r.items()) {
            if (item.productoId() == null || item.cantidad() <= 0) {
                throw new IllegalArgumentException("Cada ítem necesita productoId y una cantidad mayor a 0");
            }
        }
        // Un producto repetido en la lista suma sus cantidades
        return r.items().stream().collect(Collectors.groupingBy(VentaRequest.Item::productoId, LinkedHashMap::new,
                Collectors.summingInt(VentaRequest.Item::cantidad)));
    }

    private Venta registrarEnTransaccion(Long sucursalId, Long clienteId, Long registradaPor, Map<Long, Integer> cantidades) {
        var sucursal = catalogo.sucursal(sucursalId);
        Map<Long, Inventario> stock = inventarios.findBySucursal_IdAndProducto_IdIn(sucursalId, cantidades.keySet()).stream()
                .collect(Collectors.toMap(i -> i.getProducto().getId(), Function.identity()));

        // 1) Validar todo antes de modificar nada
        cantidades.forEach((productoId, cantidad) -> {
            Inventario i = stock.get(productoId);
            if (i == null) {
                throw new RecursoNoEncontradoException("El producto " + productoId + " no se vende en " + sucursal.getNombre());
            }
            if (!i.getProducto().isActivo()) {
                throw new IllegalArgumentException("El producto " + i.getProducto().getNombre() + " ya no está disponible");
            }
            if (!i.tieneStock(cantidad)) {
                throw new IllegalStateException("Stock insuficiente de " + i.getProducto().getNombre() + " en " + sucursal.getNombre()
                        + " (disponible: " + i.getStock() + ", solicitado: " + cantidad + ")");
            }
        });

        // 2) Descontar stock, generar órdenes de compra si corresponde y armar el detalle
        Venta venta = Venta.builder().clienteId(clienteId).registradaPor(registradaPor).sucursal(sucursal)
                .fecha(LocalDateTime.now(reloj)).build();
        cantidades.forEach((productoId, cantidad) -> {
            Inventario i = stock.get(productoId);
            i.descontar(cantidad);
            inventarioService.verificarReposicion(inventarios.save(i));
            venta.getDetalles().add(VentaDetalle.builder().producto(i.getProducto()).cantidad(cantidad)
                    .precioUnitario(i.getProducto().getPrecio()).build());
        });
        venta.setTotal(venta.calcularTotal());
        venta.setPuntosGanados(Venta.calcularPuntos(venta.getTotal()));
        return ventas.save(venta);
    }

    /** Acredita los puntos con referencia venta-N (idempotente en ms-fidelizacion). Devuelve true si cambió el estado. */
    boolean acreditarPuntos(Venta venta) {
        if (venta.getPuntosGanados() <= 0 || venta.isPuntosAcreditados()) {
            return false;
        }
        try {
            fidelizacion.acreditarPuntos(venta.getClienteId(), venta.getPuntosGanados(), "Puntos por compra #" + venta.getId(),
                    "venta-" + venta.getId());
            venta.setPuntosAcreditados(true);
            return true;
        } catch (RuntimeException e) {
            log.warn("No se pudieron acreditar los puntos de la venta {}; se reintentará: {}", venta.getId(), e.getMessage());
            return false;
        }
    }

    /** Reintento periódico de los puntos que quedaron pendientes porque ms-fidelizacion no respondía. */
    @Scheduled(fixedDelayString = "${petsalud.puntos.reintento-ms:300000}", initialDelayString = "${petsalud.puntos.reintento-ms:300000}")
    public int reintentarPuntosPendientes() {
        int acreditadas = 0;
        for (Venta v : ventas.findByPuntosAcreditadosFalseAndPuntosGanadosGreaterThan(0)) {
            if (acreditarPuntos(v)) {
                ventas.save(v);
                acreditadas++;
            }
        }
        if (acreditadas > 0) {
            log.info("Puntos reintentados y acreditados en {} ventas", acreditadas);
        }
        return acreditadas;
    }

    public Venta obtener(Long id) {
        Venta v = ventas.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Venta no encontrada"));
        Permisos.verificarAccesoAUsuario(v.getClienteId());
        return v;
    }

    public List<Venta> todas() {
        return ventas.findAllByOrderByFechaDesc();
    }

    public List<Venta> deCliente(Long clienteId) {
        Permisos.verificarAccesoAUsuario(clienteId);
        return ventas.findByClienteIdOrderByFechaDesc(clienteId);
    }
}
