package com.petsalud.usuarios.controller;

import com.petsalud.common.seguridad.Permisos;
import com.petsalud.common.seguridad.UsuarioAutenticado;
import com.petsalud.usuarios.dto.ActualizarPerfilRequest;
import com.petsalud.usuarios.dto.MisDatosResponse;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.hateoas.UsuarioModelAssembler;
import com.petsalud.usuarios.service.PrivacidadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/** Derechos del titular de los datos personales sobre su propia cuenta (siempre se aplican al usuario del token). */
@RestController
@RequestMapping("/api/privacidad")
@Tag(name = "Privacidad", description = "Derechos del titular (Ley 19.628 y Ley 21.719): acceso, portabilidad, rectificación, oposición y supresión")
public class PrivacidadController {

    private final PrivacidadService privacidadService;
    private final UsuarioModelAssembler assembler;

    public PrivacidadController(PrivacidadService privacidadService, UsuarioModelAssembler assembler) {
        this.privacidadService = privacidadService;
        this.assembler = assembler;
    }

    @Operation(summary = "Descargar mis datos", description = "Derecho de acceso y portabilidad: devuelve en JSON todos los datos personales del titular y sus mascotas.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Datos del titular")})
    @GetMapping("/mis-datos")
    public ResponseEntity<EntityModel<MisDatosResponse>> misDatos() {
        return ResponseEntity.ok(EntityModel.of(privacidadService.exportar(titular().id()),
                linkTo(methodOn(PrivacidadController.class).misDatos()).withSelfRel(),
                linkTo(methodOn(PrivacidadController.class).rectificar(null)).withRel("rectificar"),
                linkTo(methodOn(PrivacidadController.class).suprimir()).withRel("eliminar-cuenta")));
    }

    @Operation(summary = "Corregir mis datos", description = "Derecho de rectificación y oposición (por ejemplo, dejar de recibir promociones).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Datos actualizados"),
            @ApiResponse(responseCode = "409", description = "La cuenta fue eliminada")
    })
    @PutMapping("/mis-datos")
    public ResponseEntity<EntityModel<Usuario>> rectificar(@RequestBody ActualizarPerfilRequest cambios) {
        return ResponseEntity.ok(assembler.toModel(privacidadService.rectificar(titular().id(), cambios)));
    }

    @Operation(summary = "Eliminar mi cuenta",
            description = "Derecho de supresión: anonimiza los datos personales y desactiva la cuenta. El historial clínico de las mascotas se conserva sin datos que identifiquen al titular.")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Cuenta eliminada")})
    @DeleteMapping("/mi-cuenta")
    public ResponseEntity<Void> suprimir() {
        privacidadService.suprimir(titular().id());
        return ResponseEntity.noContent().build();
    }

    private UsuarioAutenticado titular() {
        return Permisos.usuarioActual().orElseThrow(() -> new AccessDeniedException("Sin sesión"));
    }
}
