package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.security.ControlAccesoPropietario;
import com.petsalud.backendpetsalud.service.VentaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ventas")
public class VentaController {

    @Autowired
    private VentaService ventaService;

    @Autowired
    private ControlAccesoPropietario controlAcceso;

    @PostMapping
    public ResponseEntity<Venta> realizarVenta(@RequestParam Long usuarioId,
                                               @RequestBody List<Long> productosIds,
                                               Authentication autenticacion) {
        controlAcceso.verificarAccesoAUsuario(usuarioId, autenticacion);
        Venta nuevaVenta = ventaService.realizarVenta(usuarioId, productosIds);
        return ResponseEntity.ok(nuevaVenta);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Venta> obtenerVentaPorId(@PathVariable Long id) {
        return ventaService.obtenerVentaPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<List<Venta>> listarVentasPorUsuario(@PathVariable Long usuarioId,
                                                              Authentication autenticacion) {
        controlAcceso.verificarAccesoAUsuario(usuarioId, autenticacion);
        return ResponseEntity.ok(ventaService.listarVentasPorUsuario(usuarioId));
    }

    @GetMapping
    public ResponseEntity<List<Venta>> listarTodasLasVentas() {
        return ResponseEntity.ok(ventaService.listarTodasLasVentas());
    }
}
