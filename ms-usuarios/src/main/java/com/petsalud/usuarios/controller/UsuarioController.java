package com.petsalud.usuarios.controller;

import com.petsalud.usuarios.dto.ActualizarPerfilRequest;
import com.petsalud.usuarios.dto.RegistroRequest;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.hateoas.UsuarioModelAssembler;
import com.petsalud.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios", description = "Registro público de clientes y administración del personal (5 roles)")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final UsuarioModelAssembler assembler;

    public UsuarioController(UsuarioService usuarioService, UsuarioModelAssembler assembler) {
        this.usuarioService = usuarioService;
        this.assembler = assembler;
    }

    @Operation(summary = "Registrarse como cliente",
            description = "Público. Exige aceptar la política de tratamiento de datos (Ley de Protección de Datos Personales). "
                    + "Siempre crea un CLIENTE y guarda la contraseña con BCrypt.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cliente registrado"),
            @ApiResponse(responseCode = "400", description = "Email inválido o repetido, contraseña corta o falta el consentimiento")
    })
    @PostMapping("/registro")
    public ResponseEntity<EntityModel<Usuario>> registrarCliente(@RequestBody RegistroRequest solicitud) {
        return creado(assembler.toModel(usuarioService.registrarCliente(solicitud)));
    }

    @Operation(summary = "Crear un usuario con rol", description = "Alta de personal: VETERINARIO, RECEPCIONISTA, ENCARGADO_INVENTARIO o ADMIN. Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o falta el rol")
    })
    @PostMapping
    public ResponseEntity<EntityModel<Usuario>> crearUsuario(@RequestBody Usuario usuario) {
        return creado(assembler.toModel(usuarioService.crearConRol(usuario)));
    }

    @Operation(summary = "Listar usuarios", description = "Filtro opcional por rol. ADMIN y RECEPCIONISTA (la recepción busca clientes para agendar).")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Colección de usuarios")})
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Usuario>>> listarUsuarios(
            @Parameter(description = "Rol a filtrar", example = "CLIENTE") @RequestParam(required = false) Rol rol) {
        return ResponseEntity.ok(CollectionModel.of(usuarioService.listar(rol).stream().map(assembler::toModel).toList(),
                linkTo(methodOn(UsuarioController.class).listarUsuarios(rol)).withSelfRel()));
    }

    @Operation(summary = "Obtener un usuario por id", description = "Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario encontrado"),
            @ApiResponse(responseCode = "404", description = "No existe un usuario con ese id")
    })
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Usuario>> obtenerUsuario(@Parameter(description = "Id", example = "5") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(usuarioService.obtenerObligatorio(id)));
    }

    @Operation(summary = "Actualizar datos de contacto de un usuario", description = "No cambia email, contraseña ni rol. Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario actualizado"),
            @ApiResponse(responseCode = "404", description = "No existe un usuario con ese id"),
            @ApiResponse(responseCode = "409", description = "La cuenta fue eliminada")
    })
    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<Usuario>> actualizarUsuario(@Parameter(description = "Id", example = "5") @PathVariable Long id,
                                                           @RequestBody ActualizarPerfilRequest cambios) {
        return ResponseEntity.ok(assembler.toModel(usuarioService.actualizarPerfil(id, cambios)));
    }

    @Operation(summary = "Dar de baja un usuario", description = "Anonimiza la cuenta: conserva el historial sin datos personales. Solo ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Usuario dado de baja"),
            @ApiResponse(responseCode = "404", description = "No existe un usuario con ese id")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarUsuario(@Parameter(description = "Id", example = "5") @PathVariable Long id) {
        usuarioService.anonimizar(id);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<EntityModel<Usuario>> creado(EntityModel<Usuario> modelo) {
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }
}
