package com.petsalud.comercial.repository;

import com.petsalud.comercial.entity.Inventario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InventarioRepository extends JpaRepository<Inventario, Long> {
    List<Inventario> findBySucursal_IdOrderByProducto_Nombre(Long sucursalId);
    List<Inventario> findByProducto_IdOrderBySucursal_Id(Long productoId);
    List<Inventario> findBySucursal_IdAndProducto_IdIn(Long sucursalId, Collection<Long> productoIds);
    Optional<Inventario> findByProducto_IdAndSucursal_Id(Long productoId, Long sucursalId);

    @Query("select i from Inventario i where i.stock < i.umbralMinimo order by i.sucursal.id, i.producto.nombre")
    List<Inventario> bajoUmbral();
}
