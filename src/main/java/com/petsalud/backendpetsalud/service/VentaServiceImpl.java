package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class VentaServiceImpl implements VentaService {

    @Autowired
    private VentaRepository ventaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private RecompensaRepository recompensaRepository;

    /**
     * Registra una venta de forma atómica.
     * Correcciones respecto al código original:
     *  - Un ID repetido en la lista significa varias unidades del mismo producto
     *    (antes lanzaba "Algunos productos no fueron encontrados").
     *  - Se valida el stock de TODOS los productos antes de descontar
     *    (antes se descontaba stock de los primeros productos aunque la venta fallara después).
     *  - Se acumulan puntos de recompensa por la compra.
     */
    @Override
    @Transactional
    public Venta realizarVenta(Long usuarioId, List<Long> productosIds) {
        if (productosIds == null || productosIds.isEmpty()) {
            throw new IllegalArgumentException("La venta debe incluir al menos un producto");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));

        // Cantidad solicitada por producto (respeta el orden de la solicitud)
        Map<Long, Long> cantidades = productosIds.stream()
                .collect(Collectors.groupingBy(Function.identity(), LinkedHashMap::new, Collectors.counting()));

        Map<Long, Producto> productosPorId = productoRepository.findAllById(cantidades.keySet()).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));

        if (productosPorId.size() != cantidades.size()) {
            throw new RecursoNoEncontradoException("Algunos productos no fueron encontrados");
        }

        // 1) Validar stock de todos los productos antes de modificar nada
        cantidades.forEach((id, cantidad) -> {
            Producto producto = productosPorId.get(id);
            if (!producto.tieneStock(cantidad.intValue())) {
                throw new IllegalStateException("El producto " + producto.getNombre() + " no tiene stock suficiente");
            }
        });

        // 2) Descontar stock y armar el detalle (una entrada por unidad)
        List<Producto> detalle = new ArrayList<>();
        cantidades.forEach((id, cantidad) -> {
            Producto producto = productosPorId.get(id);
            producto.descontarStock(cantidad.intValue());
            productoRepository.save(producto);
            for (int i = 0; i < cantidad; i++) {
                detalle.add(producto);
            }
        });

        Venta venta = Venta.builder()
                .usuario(usuario)
                .productos(detalle)
                .fecha(LocalDateTime.now())
                .build();
        venta.setTotal(venta.calcularTotal());
        venta.setPuntosGanados(Venta.calcularPuntos(venta.getTotal()));

        Venta guardada = ventaRepository.save(venta);

        // 3) Programa de recompensas
        if (guardada.getPuntosGanados() != null && guardada.getPuntosGanados() > 0) {
            recompensaRepository.save(Recompensa.builder()
                    .usuario(usuario)
                    .puntos(guardada.getPuntosGanados())
                    .descripcion("Puntos por compra #" + guardada.getId())
                    .fecha(LocalDateTime.now())
                    .build());
        }
        return guardada;
    }

    @Override
    public Optional<Venta> obtenerVentaPorId(Long id) {
        return ventaRepository.findById(id);
    }

    @Override
    public List<Venta> listarVentasPorUsuario(Long usuarioId) {
        return ventaRepository.findByUsuarioId(usuarioId);
    }

    @Override
    public List<Venta> listarTodasLasVentas() {
        return ventaRepository.findAll();
    }
}
