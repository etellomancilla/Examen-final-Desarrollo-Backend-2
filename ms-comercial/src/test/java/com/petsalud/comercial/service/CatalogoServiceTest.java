package com.petsalud.comercial.service;

import com.petsalud.comercial.Datos;
import com.petsalud.comercial.dto.ProductoRequest;
import com.petsalud.comercial.entity.CategoriaProducto;
import com.petsalud.comercial.entity.Producto;
import com.petsalud.comercial.repository.ProductoRepository;
import com.petsalud.comercial.repository.ProveedorRepository;
import com.petsalud.comercial.repository.SucursalRepository;
import com.petsalud.common.web.RecursoNoEncontradoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CatalogoService - productos, sucursales y proveedores")
class CatalogoServiceTest {

    @Mock private ProductoRepository productos;
    @Mock private SucursalRepository sucursales;
    @Mock private ProveedorRepository proveedores;
    @InjectMocks private CatalogoService service;

    private ProductoRequest solicitud(String nombre, CategoriaProducto c, Integer precio, Long proveedor) {
        return new ProductoRequest(nombre, "desc", "Marca", c, precio == null ? null : BigDecimal.valueOf(precio), proveedor);
    }

    @Test
    @DisplayName("Lista solo productos activos, con filtro por categoría")
    void listar() {
        when(productos.findByActivoTrueOrderByNombre()).thenReturn(List.of(Datos.alimento(), Datos.pipeta()));
        when(productos.findByActivoTrueAndCategoriaOrderByNombre(CategoriaProducto.MEDICAMENTOS)).thenReturn(List.of(Datos.pipeta()));
        assertThat(service.productos(null)).hasSize(2);
        assertThat(service.productos(CategoriaProducto.MEDICAMENTOS)).hasSize(1);
    }

    @Test
    @DisplayName("Crea un producto con su proveedor y nombre normalizado")
    void crear() {
        when(proveedores.findById(1L)).thenReturn(Optional.of(Datos.proveedor()));
        when(productos.save(any(Producto.class))).thenAnswer(i -> i.getArgument(0));
        Producto p = service.crear(solicitud("  Collar  ", CategoriaProducto.ACCESORIOS, 6990, 1L));
        assertThat(p.getNombre()).isEqualTo("Collar");
        assertThat(p.getProveedor().getNombre()).isEqualTo("VetFarma");
        assertThat(p.isActivo()).isTrue();
        assertThat(service.crear(solicitud("Correa", CategoriaProducto.ACCESORIOS, 100, null)).getProveedor()).isNull();
    }

    @Test
    @DisplayName("Nombre vacío, sin categoría o precio no positivo -> 400; proveedor inexistente -> 404")
    void validaciones() {
        assertThatThrownBy(() -> service.crear(solicitud(" ", CategoriaProducto.ALIMENTOS, 100, null))).hasMessageContaining("nombre");
        assertThatThrownBy(() -> service.crear(solicitud(null, CategoriaProducto.ALIMENTOS, 100, null))).hasMessageContaining("nombre");
        assertThatThrownBy(() -> service.crear(solicitud("x", null, 100, null))).hasMessageContaining("categoría");
        assertThatThrownBy(() -> service.crear(solicitud("x", CategoriaProducto.ALIMENTOS, 0, null))).hasMessageContaining("precio");
        assertThatThrownBy(() -> service.crear(solicitud("x", CategoriaProducto.ALIMENTOS, null, null))).hasMessageContaining("precio");
        when(proveedores.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.crear(solicitud("x", CategoriaProducto.ALIMENTOS, 10, 9L))).isInstanceOf(RecursoNoEncontradoException.class);
        verify(productos, never()).save(any());
    }

    @Test
    @DisplayName("Actualizar y desactivar (borrado lógico para conservar el historial de ventas)")
    void actualizarYDesactivar() {
        when(productos.findById(1L)).thenReturn(Optional.of(Datos.alimento()));
        when(productos.save(any(Producto.class))).thenAnswer(i -> i.getArgument(0));
        assertThat(service.actualizar(1L, solicitud("Alimento 15 kg", CategoriaProducto.ALIMENTOS, 49990, null)).getPrecio())
                .isEqualByComparingTo("49990");
        assertThat(service.desactivar(1L).isActivo()).isFalse();
        when(productos.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.desactivar(99L)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("Sucursales y proveedores")
    void sucursalesYProveedores() {
        when(sucursales.findAll()).thenReturn(List.of(Datos.centro()));
        when(sucursales.findById(1L)).thenReturn(Optional.of(Datos.centro()));
        when(sucursales.findById(9L)).thenReturn(Optional.empty());
        when(proveedores.findAll()).thenReturn(List.of(Datos.proveedor()));
        assertThat(service.sucursales()).hasSize(1);
        assertThat(service.sucursal(1L).getNombre()).contains("Centro");
        assertThatThrownBy(() -> service.sucursal(9L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThat(service.proveedores()).hasSize(1);
    }
}
