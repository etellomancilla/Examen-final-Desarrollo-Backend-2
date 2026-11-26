package com.petsalud.backendpetsalud.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/** Permite verificar las credenciales (login HTTP Basic) y conocer el rol del usuario autenticado. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> usuarioActual(Authentication autenticacion) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("email", autenticacion.getName());
        datos.put("roles", autenticacion.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
        return ResponseEntity.ok(datos);
    }
}
