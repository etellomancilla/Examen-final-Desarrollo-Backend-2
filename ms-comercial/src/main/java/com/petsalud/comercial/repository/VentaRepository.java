package com.petsalud.comercial.repository;

import com.petsalud.comercial.dto.reportes.ProductoVendido;
import com.petsalud.comercial.dto.reportes.VentasPorCategoria;
import com.petsalud.comercial.dto.reportes.VentasPorMes;
import com.petsalud.comercial.dto.reportes.VentasPorSucursal;
import com.petsalud.comercial.entity.Venta;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface VentaRepository extends JpaRepository<Venta, Long> {
    List<Venta> findAllByOrderByFechaDesc();
    List<Venta> findByClienteIdOrderByFechaDesc(Long clienteId);
    List<Venta> findByPuntosAcreditadosFalseAndPuntosGanadosGreaterThan(int puntos);

    @Query("select new com.petsalud.comercial.dto.reportes.ProductoVendido(p.id, p.nombre, p.categoria, sum(d.cantidad), sum(d.precioUnitario * d.cantidad)) "
            + "from Venta v join v.detalles d join d.producto p group by p.id, p.nombre, p.categoria order by sum(d.cantidad) desc, p.nombre")
    List<ProductoVendido> productosMasVendidos(Pageable limite);

    @Query("select new com.petsalud.comercial.dto.reportes.VentasPorMes(year(v.fecha), month(v.fecha), count(v), sum(v.total)) "
            + "from Venta v group by year(v.fecha), month(v.fecha) order by year(v.fecha), month(v.fecha)")
    List<VentasPorMes> ventasPorMes();

    @Query("select new com.petsalud.comercial.dto.reportes.VentasPorSucursal(s.id, s.nombre, count(v), sum(v.total)) "
            + "from Venta v join v.sucursal s group by s.id, s.nombre order by sum(v.total) desc")
    List<VentasPorSucursal> ventasPorSucursal();

    @Query("select new com.petsalud.comercial.dto.reportes.VentasPorCategoria(p.categoria, sum(d.cantidad), sum(d.precioUnitario * d.cantidad)) "
            + "from Venta v join v.detalles d join d.producto p group by p.categoria order by sum(d.precioUnitario * d.cantidad) desc")
    List<VentasPorCategoria> ventasPorCategoria();
}
