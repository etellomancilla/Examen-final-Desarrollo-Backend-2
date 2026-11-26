package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.LoginRequest;
import com.petsalud.backendpetsalud.dto.LoginResponse;
import com.petsalud.backendpetsalud.security.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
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
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtService jwtService;

    /**
     * Login: valida email + contraseña y devuelve un JWT.
     * Credenciales incorrectas -> 401 con mensaje genérico (no revela si el email existe).
     */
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

    /** Devuelve el usuario autenticado por el token. */
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> usuarioActual(Authentication autenticacion) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("email", autenticacion.getName());
        datos.put("roles", autenticacion.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
        return ResponseEntity.ok(datos);
    }
}
