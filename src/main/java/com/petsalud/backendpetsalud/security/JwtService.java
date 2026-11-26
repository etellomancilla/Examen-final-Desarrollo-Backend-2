package com.petsalud.backendpetsalud.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Emite y valida tokens JWT firmados con HMAC-SHA256.
 * El token contiene: sub (email), rol, iss, iat, exp y jti (identificador único).
 */
@Service
public class JwtService {

    static final String EMISOR = "petsalud-backend";
    static final int LARGO_MINIMO_CLAVE = 32; // 256 bits, requerido por HS256

    private final SecretKey clave;
    private final Duration vigencia;

    public JwtService(@Value("${petsalud.jwt.secret:}") String secreto,
                      @Value("${petsalud.jwt.expiracion-minutos:60}") long expiracionMinutos) {
        if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < LARGO_MINIMO_CLAVE) {
            // Fail-fast: nunca arrancar con una clave vacía, por defecto o débil
            throw new IllegalStateException("petsalud.jwt.secret (JWT_SECRET) debe tener al menos "
                    + LARGO_MINIMO_CLAVE + " caracteres");
        }
        if (expiracionMinutos <= 0) {
            throw new IllegalStateException("petsalud.jwt.expiracion-minutos debe ser mayor a 0");
        }
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.vigencia = Duration.ofMinutes(expiracionMinutos);
    }

    public String generarToken(UserDetails usuario) {
        Instant ahora = Instant.now();
        String rol = usuario.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("");
        return Jwts.builder()
                .issuer(EMISOR)
                .subject(usuario.getUsername())
                .claim("rol", rol)
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(vigencia)))
                .signWith(clave, Jwts.SIG.HS256) // algoritmo fijo (si no, jjwt lo elige según el largo de la clave)
                .compact();
    }

    /**
     * Verifica firma, emisor y expiración. Lanza {@link JwtException} si el token
     * está adulterado, vencido, mal formado o firmado con otra clave.
     */
    public Claims validarToken(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .requireIssuer(EMISOR)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extraerEmail(String token) {
        return validarToken(token).getSubject();
    }

    public long getVigenciaSegundos() {
        return vigencia.toSeconds();
    }
}
