package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.LoginRequest;
import com.petsalud.backendpetsalud.dto.LoginResponse;
import com.petsalud.backendpetsalud.security.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping(value = "/api/auth", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Autenticación", description = "Login con email y contraseña; entrega el token JWT para el resto de la API")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtService jwtService;

    @Operation(summary = "Iniciar sesión",
            description = "Valida email y contraseña (BCrypt) y devuelve un token JWT firmado con HS256 que dura 60 minutos. "
                    + "Ante credenciales incorrectas responde siempre el mismo mensaje, para no revelar qué emails existen.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login correcto: token emitido"),
            @ApiResponse(responseCode = "400", description = "Falta el email o la contraseña"),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas")
    })
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest solicitud) {
        if (solicitud.email() == null || solicitud.email().isBlank()
                || solicitud.password() == null || solicitud.password().isBlank()) {
            throw new IllegalArgumentException("Email y contraseña son obligatorios");
        }
        Authentication autenticacion = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(solicitud.email().trim().toLowerCase(), solicitud.password()));
        UserDetails usuario = (UserDetails) autenticacion.getPrincipal();
        String rol = usuario.getAuthorities().stream().map(GrantedAuthority::getAuthority).findFirst().orElse("");
        return ResponseEntity.ok(new LoginResponse(
                jwtService.generarToken(usuario), "Bearer", jwtService.getVigenciaSegundos(), usuario.getUsername(), rol));
    }

    @Operation(summary = "Ver el usuario autenticado", description = "Devuelve el email y los roles del dueño del token.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Datos del usuario autenticado")})
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> usuarioActual(@Parameter(hidden = true) Authentication autenticacion) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("email", autenticacion.getName());
        datos.put("roles", autenticacion.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
        return ResponseEntity.ok(datos);
    }
}
