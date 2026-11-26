package com.petsalud.backendpetsalud.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Respuestas JSON uniformes para 401 (no autenticado) y 403 (sin permiso),
 * con la cabecera WWW-Authenticate: Bearer definida en RFC 6750.
 */
@Component
public class RespuestasSeguridadJson implements AuthenticationEntryPoint, AccessDeniedHandler {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        Object errorJwt = request.getAttribute(JwtAuthenticationFilter.ATRIBUTO_ERROR);
        String desafio = errorJwt != null
                ? "Bearer error=\"invalid_token\", error_description=\"" + errorJwt + "\""
                : "Bearer";
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, desafio);
        escribir(response, HttpStatus.UNAUTHORIZED,
                errorJwt != null ? errorJwt.toString() : "Se requiere autenticación (token Bearer)");
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        escribir(response, HttpStatus.FORBIDDEN, "No tiene permisos para acceder a este recurso");
    }

    private void escribir(HttpServletResponse response, HttpStatus status, String mensaje) throws IOException {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("timestamp", LocalDateTime.now().toString());
        cuerpo.put("status", status.value());
        cuerpo.put("error", status.getReasonPhrase());
        cuerpo.put("mensaje", mensaje);
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        MAPPER.writeValue(response.getOutputStream(), cuerpo);
    }
}
