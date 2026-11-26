package com.petsalud.backendpetsalud.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Lee la cabecera "Authorization: Bearer &lt;token&gt;", valida el JWT y autentica la petición.
 * El usuario se recarga desde la base de datos en cada petición, de modo que un usuario
 * eliminado o con el rol cambiado no conserva permisos antiguos aunque su token siga vigente.
 * No se registra como @Component para que no se ejecute también fuera de la cadena de seguridad.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    static final String PREFIJO = "Bearer ";
    static final String ATRIBUTO_ERROR = "petsalud.jwt.error";

    private final JwtService jwtService;
    private final UsuarioDetailsService usuarioDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService, UsuarioDetailsService usuarioDetailsService) {
        this.jwtService = jwtService;
        this.usuarioDetailsService = usuarioDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String cabecera = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecera != null && cabecera.startsWith(PREFIJO)) {
            String token = cabecera.substring(PREFIJO.length()).trim();
            try {
                String email = jwtService.extraerEmail(token);
                UserDetails usuario = usuarioDetailsService.loadUserByUsername(email);
                UsernamePasswordAuthenticationToken autenticacion =
                        new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities());
                autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(autenticacion);
            } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
                // Token inválido/vencido o usuario inexistente: la petición sigue como anónima
                // y el punto de entrada responderá 401 si el recurso requiere autenticación.
                SecurityContextHolder.clearContext();
                request.setAttribute(ATRIBUTO_ERROR, "Token inválido o expirado");
            }
        }
        chain.doFilter(request, response);
    }
}
