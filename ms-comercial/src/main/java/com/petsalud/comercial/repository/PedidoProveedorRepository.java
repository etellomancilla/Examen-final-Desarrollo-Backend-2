package com.petsalud.comercial.repository;

import com.petsalud.comercial.entity.EstadoPedido;
import com.petsalud.comercial.entity.PedidoProveedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoProveedorRepository extends JpaRepository<PedidoProveedor, Long> {
    List<PedidoProveedor> findAllByOrderByFechaCreacionDesc();
    List<PedidoProveedor> findByEstadoOrderByFechaCreacionDesc(EstadoPedido estado);
    boolean existsByProducto_IdAndSucursal_IdAndEstado(Long productoId, Long sucursalId, EstadoPedido estado);
}
