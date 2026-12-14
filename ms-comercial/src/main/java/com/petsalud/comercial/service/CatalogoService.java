package com.petsalud.comercial.service;

import com.petsalud.comercial.dto.ProductoRequest;
import com.petsalud.comercial.entity.CategoriaProducto;
import com.petsalud.comercial.entity.Producto;
import com.petsalud.comercial.entity.Proveedor;
import com.petsalud.comercial.entity.Sucursal;
import com.petsalud.comercial.repository.ProductoRepository;
import com.petsalud.comercial.repository.ProveedorRepository;
import com.petsalud.comercial.repository.SucursalRepository;
import com.petsalud.common.web.RecursoNoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/** Catálogo de productos, sucursales y proveedores. */
@Service
public class CatalogoService {

    private final ProductoRepository productos;
    private final SucursalRepository sucursales;
    private final ProveedorRepository proveedores;

    public CatalogoService(ProductoRepository productos, SucursalRepository sucursales, ProveedorRepository proveedores) {
        this.productos = productos;
        this.sucursales = sucursales;
        this.proveedores = proveedores;
    }

    public List<Producto> productos(CategoriaProducto categoria) {
        return categoria == null ? productos.findByActivoTrueOrderByNombre() : productos.findByActivoTrueAndCategoriaOrderByNombre(categoria);
    }

    public Producto producto(Long id) {
        return productos.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado"));
    }

    @Transactional
    public Producto crear(ProductoRequest r) {
        Producto p = new Producto();
        aplicar(p, r);
        return productos.save(p);
    }

    @Transactional
    public Producto actualizar(Long id, ProductoRequest r) {
        Producto p = producto(id);
        aplicar(p, r);
        return productos.save(p);
    }

    /** No se borra: queda en el historial de ventas y deja de ofrecerse. */
    @Transactional
    public Producto desactivar(Long id) {
        Producto p = producto(id);
        p.setActivo(false);
        return productos.save(p);
    }

    private void aplicar(Producto p, ProductoRequest r) {
        if (r.nombre() == null || r.nombre().isBlank()) {
            throw new IllegalArgumentException("El nombre del producto es obligatorio");
        }
        if (r.categoria() == null) {
            throw new IllegalArgumentException("La categoría es obligatoria (MEDICAMENTOS, ACCESORIOS o ALIMENTOS)");
        }
        if (r.precio() == null || r.precio().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor a 0");
        }
        p.setNombre(r.nombre().trim());
        p.setDescripcion(r.descripcion());
        p.setMarca(r.marca());
        p.setCategoria(r.categoria());
        p.setPrecio(r.precio());
        p.setProveedor(r.proveedorId() == null ? null : proveedor(r.proveedorId()));
    }

    public List<Sucursal> sucursales() {
        return sucursales.findAll();
    }

    public Sucursal sucursal(Long id) {
        return sucursales.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Sucursal no encontrada"));
    }

    public List<Proveedor> proveedores() {
        return proveedores.findAll();
    }

    public Proveedor proveedor(Long id) {
        return proveedores.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Proveedor no encontrado"));
    }
}
