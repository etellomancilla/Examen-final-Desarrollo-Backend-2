package com.petsalud.usuarios.controller;

import com.petsalud.common.seguridad.JwtService;
import com.petsalud.common.seguridad.Permisos;
import com.petsalud.common.seguridad.UsuarioAutenticado;
import com.petsalud.usuarios.dto.LoginRequest;
import com.petsalud.usuarios.dto.LoginResponse;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.repository.UsuarioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api/auth", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Autenticación", description = "Login con email y contraseña; entrega el JWT que aceptan todos los microservicios")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final JwtService jwtService;

    public AuthController(AuthenticationManager authenticationManager, UsuarioRepository usuarioRepository, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.usuarioRepository = usuarioRepository;
        this.jwtService = jwtService;
    }

    @Operation(summary = "Iniciar sesión",
            description = "Valida email y contraseña (BCrypt) y entrega un JWT HS256 de 60 minutos con el id y el rol del usuario. "
                    + "Ante credenciales incorrectas siempre responde el mismo mensaje, para no revelar qué emails existen.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login correcto: token emitido"),
            @ApiResponse(responseCode = "400", description = "Falta el email o la contraseña"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas")
    })
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest solicitud) {
        if (solicitud.email() == null || solicitud.email().isBlank() || solicitud.password() == null || solicitud.password().isBlank()) {
            throw new IllegalArgumentException("Email y contraseña son obligatorios");
        }
        String email = solicitud.email().trim().toLowerCase();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, solicitud.password()));
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas"));
        String token = jwtService.generarToken(usuario.getId(), usuario.getEmail(), usuario.getRol().name());
        return ResponseEntity.ok(new LoginResponse(token, "Bearer", jwtService.getVigenciaSegundos(),
                usuario.getId(), usuario.getEmail(), usuario.getRol().name()));
    }

    @Operation(summary = "Ver el usuario autenticado", description = "Devuelve id, email y rol del dueño del token.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Usuario autenticado")})
    @GetMapping("/me")
    public ResponseEntity<UsuarioAutenticado> usuarioActual() {
        return ResponseEntity.ok(Permisos.usuarioActual()
                .orElseThrow(() -> new AccessDeniedException("Sin sesión")));
    }
}
