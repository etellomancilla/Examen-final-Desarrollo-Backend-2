package com.petsalud.common.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Emite y valida tokens JWT firmados con HMAC-SHA256.
 * Todos los microservicios comparten la misma clave (JWT_SECRET), así cada uno valida el token por sí mismo
 * sin consultar al servicio de usuarios. El token lleva: sub (email), uid (id del usuario), rol, iss, iat, exp, jti.
 */
@Service
public class JwtService {

    public static final String EMISOR = "petsalud-backend";
    static final int LARGO_MINIMO_CLAVE = 32;
    static final Duration VIGENCIA_TOKEN_SERVICIO = Duration.ofMinutes(5);

    private final SecretKey clave;
    private final Duration vigencia;

    public JwtService(@Value("${petsalud.jwt.secret:}") String secreto,
                      @Value("${petsalud.jwt.expiracion-minutos:60}") long expiracionMinutos) {
        if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < LARGO_MINIMO_CLAVE) {
            throw new IllegalStateException("petsalud.jwt.secret (JWT_SECRET) debe tener al menos "
                    + LARGO_MINIMO_CLAVE + " caracteres");
        }
        if (expiracionMinutos <= 0) {
            throw new IllegalStateException("petsalud.jwt.expiracion-minutos debe ser mayor a 0");
        }
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.vigencia = Duration.ofMinutes(expiracionMinutos);
    }

    public String generarToken(Long usuarioId, String email, String rol) {
        return construir(usuarioId, email, rol, vigencia);
    }

    /** Token de corta duración que un microservicio usa para llamar a los endpoints internos de otro. */
    public String generarTokenServicio(String nombreServicio) {
        return construir(0L, nombreServicio, Roles.SERVICIO, VIGENCIA_TOKEN_SERVICIO);
    }

    private String construir(Long usuarioId, String sujeto, String rol, Duration duracion) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .issuer(EMISOR)
                .subject(sujeto)
                .claim("uid", usuarioId)
                .claim("rol", rol)
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(duracion)))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    /** Verifica firma, emisor y expiración; lanza {@link JwtException} si el token no es válido. */
    public Claims validarToken(String token) {
        return Jwts.parser().verifyWith(clave).requireIssuer(EMISOR).build().parseSignedClaims(token).getPayload();
    }

    public UsuarioAutenticado leerUsuario(String token) {
        Claims claims = validarToken(token);
        Number uid = claims.get("uid", Number.class);
        String rol = claims.get("rol", String.class);
        if (uid == null || rol == null || rol.isBlank()) {
            throw new JwtException("El token no contiene uid o rol");
        }
        return new UsuarioAutenticado(uid.longValue(), claims.getSubject(), rol);
    }

    public long getVigenciaSegundos() {
        return vigencia.toSeconds();
    }
}
