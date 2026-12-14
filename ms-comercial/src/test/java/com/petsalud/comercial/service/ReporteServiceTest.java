package com.petsalud.comercial.service;

import com.petsalud.comercial.dto.reportes.ProductoVendido;
import com.petsalud.comercial.entity.CategoriaProducto;
import com.petsalud.comercial.repository.VentaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReporteService - reportes de demanda y tendencias")
class ReporteServiceTest {

    @Mock private VentaRepository ventas;
    @InjectMocks private ReporteService service;

    @Test
    @DisplayName("Ranking con límite; fuera de 1..50 -> 400")
    void ranking() {
        when(ventas.productosMasVendidos(PageRequest.of(0, 5)))
                .thenReturn(List.of(new ProductoVendido(1L, "Alimento", CategoriaProducto.ALIMENTOS, 9L, BigDecimal.TEN)));
        assertThat(service.productosMasVendidos(5)).hasSize(1);
        assertThatThrownBy(() -> service.productosMasVendidos(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.productosMasVendidos(51)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Delegación de los reportes agregados")
    void agregados() {
        when(ventas.ventasPorMes()).thenReturn(List.of());
        when(ventas.ventasPorSucursal()).thenReturn(List.of());
        when(ventas.ventasPorCategoria()).thenReturn(List.of());
        assertThat(service.ventasPorMes()).isEmpty();
        assertThat(service.ventasPorSucursal()).isEmpty();
        assertThat(service.ventasPorCategoria()).isEmpty();
    }
}
