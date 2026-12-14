package com.petsalud.comercial.datos;

import com.petsalud.comercial.entity.*;
import com.petsalud.comercial.repository.*;
import com.petsalud.comercial.service.InventarioService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Datos de demostración: 4 sucursales (RM y Valparaíso), proveedores, catálogo, stock por sucursal
 * (algunos productos bajo el umbral generan sus órdenes de compra al iniciar) y ventas de meses anteriores para los reportes.
 * Los puntos de esas ventas ya están cargados en ms-fidelizacion con las referencias venta-1 a venta-5.
 */
@Component
@ConditionalOnProperty(name = "petsalud.demo.datos", havingValue = "true")
public class DatosDemo implements CommandLineRunner {

    private final SucursalRepository sucursales;
    private final ProveedorRepository proveedores;
    private final ProductoRepository productos;
    private final InventarioRepository inventarios;
    private final VentaRepository ventas;
    private final InventarioService inventarioService;
    private final Clock reloj;

    public DatosDemo(SucursalRepository sucursales, ProveedorRepository proveedores, ProductoRepository productos,
                     InventarioRepository inventarios, VentaRepository ventas, InventarioService inventarioService, Clock reloj) {
        this.sucursales = sucursales;
        this.proveedores = proveedores;
        this.productos = productos;
        this.inventarios = inventarios;
        this.ventas = ventas;
        this.inventarioService = inventarioService;
        this.reloj = reloj;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (sucursales.count() > 0) {
            return;
        }
        List<Sucursal> s = sucursales.saveAll(List.of(
                sucursal("PetSalud Santiago Centro", "Metropolitana", "Santiago", "Av. Libertador Bernardo O'Higgins 1450", "+56 2 2611 1450"),
                sucursal("PetSalud Providencia", "Metropolitana", "Providencia", "Av. Providencia 2133", "+56 2 2622 2133"),
                sucursal("PetSalud Maipú", "Metropolitana", "Maipú", "Av. Pajaritos 3050", "+56 2 2633 3050"),
                sucursal("PetSalud Viña del Mar", "Valparaíso", "Viña del Mar", "Av. Libertad 765", "+56 32 264 0765")));

        Proveedor farmacia = proveedores.save(Proveedor.builder().nombre("Laboratorio VetFarma Chile").rut("76.111.222-3")
                .email("pedidos@vetfarma.cl").telefono("+56 2 2700 1100").build());
        Proveedor alimentos = proveedores.save(Proveedor.builder().nombre("Distribuidora NutriPet SpA").rut("77.333.444-5")
                .email("ventas@nutripet.cl").telefono("+56 2 2700 2200").build());
        Proveedor accesorios = proveedores.save(Proveedor.builder().nombre("Importadora PetStyle Ltda.").rut("78.555.666-7")
                .email("comercial@petstyle.cl").telefono("+56 2 2700 3300").build());

        List<Producto> p = productos.saveAll(List.of(
                producto("Alimento Premium Perro Adulto 3 kg", "NutriPet", CategoriaProducto.ALIMENTOS, 15990, alimentos),
                producto("Alimento Gato Esterilizado 1,5 kg", "NutriPet", CategoriaProducto.ALIMENTOS, 12490, alimentos),
                producto("Antiparasitario externo pipeta 10-20 kg", "VetFarma", CategoriaProducto.MEDICAMENTOS, 12990, farmacia),
                producto("Amoxicilina 250 mg x 10 comprimidos", "VetFarma", CategoriaProducto.MEDICAMENTOS, 8990, farmacia),
                producto("Meloxicam suspensión oral 1,5 mg/ml", "VetFarma", CategoriaProducto.MEDICAMENTOS, 10490, farmacia),
                producto("Collar reflectante ajustable", "PetStyle", CategoriaProducto.ACCESORIOS, 6990, accesorios),
                producto("Correa retráctil 5 m", "PetStyle", CategoriaProducto.ACCESORIOS, 14990, accesorios),
                producto("Cama ortopédica mediana", "PetStyle", CategoriaProducto.ACCESORIOS, 29990, accesorios),
                producto("Snack dental perro x7", "NutriPet", CategoriaProducto.ALIMENTOS, 4990, alimentos),
                producto("Arena sanitaria aglomerante 10 kg", "PetStyle", CategoriaProducto.ACCESORIOS, 9990, accesorios)));

        for (Sucursal sucursal : s) {
            for (Producto producto : p) {
                int stock = 18 + (int) ((producto.getId() * 7 + sucursal.getId() * 5) % 20);
                inventarios.save(Inventario.builder().producto(producto).sucursal(sucursal).stock(stock).umbralMinimo(8).cantidadReposicion(25).build());
            }
        }
        // Casos para la demostración: stock justo sobre el umbral (una venta de 3 unidades genera la orden automática)
        // y tres productos ya bajo el umbral, que generan sus órdenes al iniciar.
        fijarStock(p.get(0), s.get(0), 10);
        fijarStock(p.get(2), s.get(1), 4);
        fijarStock(p.get(3), s.get(2), 3);
        fijarStock(p.get(0), s.get(3), 6);
        inventarios.bajoUmbral().forEach(inventarioService::verificarReposicion);

        LocalDateTime ahora = LocalDateTime.now(reloj);
        venta(5L, s.get(0), ahora.minusMonths(3), p.get(0), 2, p.get(8), 3);
        venta(6L, s.get(3), ahora.minusMonths(2), p.get(2), 1, p.get(5), 1);
        venta(5L, s.get(1), ahora.minusMonths(1), p.get(1), 2, p.get(9), 1);
        venta(6L, s.get(0), ahora.minusMonths(1).plusDays(3), p.get(0), 1, p.get(3), 1);
        venta(5L, s.get(2), ahora.minusDays(10), p.get(8), 2, p.get(6), 1);
    }

    private static Sucursal sucursal(String nombre, String region, String comuna, String direccion, String telefono) {
        return Sucursal.builder().nombre(nombre).region(region).comuna(comuna).direccion(direccion).telefono(telefono).build();
    }

    private static Producto producto(String nombre, String marca, CategoriaProducto categoria, int precio, Proveedor proveedor) {
        return Producto.builder().nombre(nombre).marca(marca).categoria(categoria).precio(BigDecimal.valueOf(precio)).proveedor(proveedor).build();
    }

    private void fijarStock(Producto producto, Sucursal sucursal, int stock) {
        inventarios.findByProducto_IdAndSucursal_Id(producto.getId(), sucursal.getId()).ifPresent(i -> {
            i.setStock(stock);
            inventarios.save(i);
        });
    }

    private void venta(Long cliente, Sucursal sucursal, LocalDateTime fecha, Producto p1, int c1, Producto p2, int c2) {
        Venta v = Venta.builder().clienteId(cliente).registradaPor(3L).sucursal(sucursal).fecha(fecha).build();
        v.getDetalles().add(VentaDetalle.builder().producto(p1).cantidad(c1).precioUnitario(p1.getPrecio()).build());
        v.getDetalles().add(VentaDetalle.builder().producto(p2).cantidad(c2).precioUnitario(p2.getPrecio()).build());
        v.setTotal(v.calcularTotal());
        v.setPuntosGanados(Venta.calcularPuntos(v.getTotal()));
        v.setPuntosAcreditados(true);
        ventas.save(v);
    }
}
