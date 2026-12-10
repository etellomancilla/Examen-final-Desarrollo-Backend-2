package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.hateoas.Permisos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Punto de entrada HATEOAS: desde aquí un cliente de la API descubre el resto de los recursos
 * sin conocer las rutas de antemano. Los enlaces dependen del rol de quien consulta.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Inicio", description = "Punto de entrada de la API con los enlaces a los recursos disponibles")
public class ApiRootController {

    @Operation(summary = "Punto de entrada de la API",
            description = "Público. Sin token muestra login, registro y documentación; con token agrega los recursos "
                    + "que el rol del usuario puede usar.")
    @SecurityRequirements
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Enlaces a los recursos disponibles")})
    @GetMapping
    public ResponseEntity<RepresentationModel<?>> raiz() {
        RepresentationModel<?> raiz = new RepresentationModel<>();
        raiz.add(linkTo(methodOn(ApiRootController.class).raiz()).withSelfRel());
        raiz.add(linkTo(methodOn(AuthController.class).login(null)).withRel("login"));
        raiz.add(linkTo(methodOn(UsuarioController.class).registrarUsuario(null)).withRel("registro"));
        raiz.add(Link.of(linkTo(ApiRootController.class).toUriComponentsBuilder().replacePath("/v3/api-docs").toUriString(),
                "documentacion-openapi"));
        raiz.add(Link.of(linkTo(ApiRootController.class).toUriComponentsBuilder().replacePath("/swagger-ui.html").toUriString(),
                "swagger-ui"));

        if (Permisos.tieneAlgunRol(Permisos.CLIENTE, Permisos.VETERINARIO, Permisos.ADMIN)) {
            raiz.add(linkTo(methodOn(AuthController.class).usuarioActual(null)).withRel("usuario-actual"));
            raiz.add(linkTo(methodOn(ProductoController.class).listarProductos()).withRel("productos"));
        }
        if (Permisos.tieneAlgunRol(Permisos.CLIENTE, Permisos.ADMIN)) {
            raiz.add(linkTo(methodOn(CitaController.class).agendarCita(null)).withRel("agendar-cita"));
        }
        if (Permisos.esPersonalClinico()) {
            raiz.add(linkTo(methodOn(CitaController.class).listarTodas()).withRel("citas"));
            raiz.add(linkTo(methodOn(ExpedienteMedicoController.class).listarTodos()).withRel("expedientes"));
            raiz.add(linkTo(methodOn(MascotaController.class).listarTodas()).withRel("mascotas"));
        }
        if (Permisos.esAdmin()) {
            raiz.add(linkTo(methodOn(VentaController.class).listarTodasLasVentas()).withRel("ventas"));
            raiz.add(linkTo(methodOn(RecompensaController.class).listarTodas()).withRel("recompensas"));
            raiz.add(linkTo(methodOn(UsuarioController.class).listarUsuarios()).withRel("usuarios"));
        }
        return ResponseEntity.ok(raiz);
    }
}
