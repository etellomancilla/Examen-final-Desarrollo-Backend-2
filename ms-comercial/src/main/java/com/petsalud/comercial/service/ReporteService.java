package com.petsalud.comercial.service;

import com.petsalud.comercial.dto.reportes.ProductoVendido;
import com.petsalud.comercial.dto.reportes.VentasPorCategoria;
import com.petsalud.comercial.dto.reportes.VentasPorMes;
import com.petsalud.comercial.dto.reportes.VentasPorSucursal;
import com.petsalud.comercial.repository.VentaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

/** Reportes para la toma de decisiones: productos más demandados y tendencias de compra. */
@Service
public class ReporteService {

    private final VentaRepository ventas;

    public ReporteService(VentaRepository ventas) {
        this.ventas = ventas;
    }

    public List<ProductoVendido> productosMasVendidos(int limite) {
        if (limite < 1 || limite > 50) {
            throw new IllegalArgumentException("El límite debe estar entre 1 y 50");
        }
        return ventas.productosMasVendidos(PageRequest.of(0, limite));
    }

    public List<VentasPorMes> ventasPorMes() {
        return ventas.ventasPorMes();
    }

    public List<VentasPorSucursal> ventasPorSucursal() {
        return ventas.ventasPorSucursal();
    }

    public List<VentasPorCategoria> ventasPorCategoria() {
        return ventas.ventasPorCategoria();
    }
}
