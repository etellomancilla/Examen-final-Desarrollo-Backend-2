package com.petsalud.common.seguridad;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Lee "Authorization: Bearer &lt;token&gt;", valida el JWT y autentica la petición con el usuario y rol del token.
 * No se registra como @Component para que no se ejecute fuera de la cadena de Spring Security.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    static final String PREFIJO = "Bearer ";
    public static final String ATRIBUTO_ERROR = "petsalud.jwt.error";

    private final JwtService jwtService;
    private final VerificadorUsuarioActivo verificador;

    public JwtAuthenticationFilter(JwtService jwtService, VerificadorUsuarioActivo verificador) {
        this.jwtService = jwtService;
        this.verificador = verificador != null ? verificador : usuario -> usuario;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String cabecera = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecera != null && cabecera.startsWith(PREFIJO)) {
            try {
                UsuarioAutenticado usuario = verificador.verificar(jwtService.leerUsuario(cabecera.substring(PREFIJO.length()).trim()));
                UsernamePasswordAuthenticationToken autenticacion = new UsernamePasswordAuthenticationToken(
                        usuario, null, List.of(new SimpleGrantedAuthority(usuario.rol())));
                autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(autenticacion);
            } catch (JwtException | IllegalArgumentException | UsuarioInactivoException e) {
                SecurityContextHolder.clearContext();
                request.setAttribute(ATRIBUTO_ERROR, "Token inválido o expirado");
            }
        }
        chain.doFilter(request, response);
    }
}
