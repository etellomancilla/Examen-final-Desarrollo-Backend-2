package com.petsalud.usuarios.controller;

import com.petsalud.common.seguridad.Permisos;
import com.petsalud.common.seguridad.Roles;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.petsalud.common.web.EnlacesGateway.enlace;

/**
 * Punto de entrada HATEOAS de toda la API: desde aquí un cliente descubre los recursos de los cuatro
 * microservicios sin conocer las rutas de antemano. Los enlaces dependen del rol de quien consulta.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Inicio", description = "Punto de entrada de la API con enlaces a los recursos de todos los microservicios")
public class ApiRootController {

    @Operation(summary = "Punto de entrada de la API", description = "Público. Sin token muestra login, registro, catálogo, sucursales y documentación; con token agrega los recursos permitidos al rol.")
    @SecurityRequirements
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Enlaces a los recursos disponibles")})
    @GetMapping
    public ResponseEntity<RepresentationModel<?>> raiz() {
        RepresentationModel<?> raiz = new RepresentationModel<>();
        raiz.add(enlace("/api", "self"), enlace("/api/auth/login", "login"), enlace("/api/usuarios/registro", "registro"),
                enlace("/swagger-ui.html", "swagger-ui"), enlace("/api/productos", "productos"),
                enlace("/api/sucursales", "sucursales"));
        Permisos.usuarioActual().ifPresent(u -> {
            raiz.add(enlace("/api/auth/me", "usuario-actual"));
            if (Roles.CLIENTE.equals(u.rol())) {
                raiz.add(enlace("/api/mascotas/propietario/" + u.id(), "mis-mascotas"),
                        enlace("/api/citas/cliente/" + u.id(), "mis-citas"),
                        enlace("/api/ventas/cliente/" + u.id(), "mis-compras"),
                        enlace("/api/recompensas/usuario/" + u.id() + "/saldo", "mis-puntos"),
                        enlace("/api/notificaciones/usuario/" + u.id(), "mis-notificaciones"),
                        enlace("/api/privacidad/mis-datos", "mis-datos-personales"));
            }
        });
        if (Permisos.tieneAlgunRol(Roles.CLIENTE, Roles.RECEPCIONISTA, Roles.ADMIN)) {
            raiz.add(enlace("/api/citas", "agendar-cita"));
        }
        if (Permisos.tieneAlgunRol(Roles.VETERINARIO, Roles.RECEPCIONISTA, Roles.ADMIN)) {
            raiz.add(enlace("/api/citas", "citas"), enlace("/api/mascotas", "mascotas"));
        }
        if (Permisos.esPersonalClinico()) {
            raiz.add(enlace("/api/expedientes", "expedientes"));
        }
        if (Permisos.tieneAlgunRol(Roles.ENCARGADO_INVENTARIO, Roles.ADMIN)) {
            raiz.add(enlace("/api/inventario/alertas", "alertas-stock"), enlace("/api/pedidos", "pedidos-proveedores"));
        }
        if (Permisos.esAdmin()) {
            raiz.add(enlace("/api/usuarios", "usuarios"), enlace("/api/ventas", "ventas"),
                    enlace("/api/reportes/productos-mas-vendidos", "reportes"), enlace("/api/notificaciones/campanias", "campanias"));
        }
        return ResponseEntity.ok(raiz);
    }
}
