package com.petsalud.common.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.IncorrectClaimException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import static org.assertj.core.api.Assertions.*;

@DisplayName("JwtService - emisión y validación de tokens compartidos entre microservicios")
class JwtServiceTest {

    static final String SECRETO = "clave-de-pruebas-petsalud-0123456789-abcdefghijklmnop";
    private final JwtService jwt = new JwtService(SECRETO, 60);

    @Test
    @DisplayName("El token lleva email, uid, rol, emisor, jti y vence en 60 minutos")
    void claims() {
        String token = jwt.generarToken(5L, "ana@mail.cl", Roles.CLIENTE);
        Claims c = jwt.validarToken(token);
        assertThat(c.getSubject()).isEqualTo("ana@mail.cl");
        assertThat(c.get("uid", Number.class).longValue()).isEqualTo(5L);
        assertThat(c.get("rol", String.class)).isEqualTo("CLIENTE");
        assertThat(c.getIssuer()).isEqualTo(JwtService.EMISOR);
        assertThat(c.getId()).isNotBlank();
        assertThat(c.getExpiration().getTime() - c.getIssuedAt().getTime()).isEqualTo(3_600_000L);
        assertThat(jwt.getVigenciaSegundos()).isEqualTo(3600);
        String header = new String(Base64.getUrlDecoder().decode(token.split("\\.")[0]), StandardCharsets.UTF_8);
        assertThat(header).contains("\"alg\":\"HS256\"");
    }

    @Test
    @DisplayName("leerUsuario devuelve id, email y rol; el token no contiene la contraseña")
    void leerUsuario() {
        String token = jwt.generarToken(2L, "vet@petsalud.cl", Roles.VETERINARIO);
        assertThat(jwt.leerUsuario(token)).isEqualTo(new UsuarioAutenticado(2L, "vet@petsalud.cl", "VETERINARIO"));
        String payload = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        assertThat(payload).doesNotContain("password");
    }

    @Test
    @DisplayName("El token de servicio tiene rol SERVICIO y dura solo 5 minutos")
    void tokenServicio() {
        Claims c = jwt.validarToken(jwt.generarTokenServicio("ms-clinica"));
        assertThat(c.get("rol", String.class)).isEqualTo(Roles.SERVICIO);
        assertThat(c.getSubject()).isEqualTo("ms-clinica");
        assertThat(c.getExpiration().getTime() - c.getIssuedAt().getTime()).isEqualTo(300_000L);
    }

    @Test
    @DisplayName("Un token firmado por OTRO servicio con la misma clave es válido (clave compartida)")
    void claveCompartida() {
        String deOtroServicio = new JwtService(SECRETO, 30).generarToken(5L, "ana@mail.cl", Roles.CLIENTE);
        assertThat(jwt.leerUsuario(deOtroServicio).id()).isEqualTo(5L);
    }

    @Test
    @DisplayName("Error: token firmado con otra clave, vencido, de otro emisor, sin firma o mal formado")
    void tokensInvalidos() {
        String ajeno = new JwtService("otra-clave-totalmente-distinta-0123456789-xyz", 60).generarToken(1L, "x", "ADMIN");
        assertThatThrownBy(() -> jwt.validarToken(ajeno)).isInstanceOf(SignatureException.class);

        Instant pasado = Instant.now().minusSeconds(600);
        var clave = Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8));
        String vencido = Jwts.builder().issuer(JwtService.EMISOR).subject("x").claim("uid", 1).claim("rol", "ADMIN")
                .issuedAt(Date.from(pasado)).expiration(Date.from(pasado.plusSeconds(60))).signWith(clave).compact();
        assertThatThrownBy(() -> jwt.validarToken(vencido)).isInstanceOf(ExpiredJwtException.class);

        String otroEmisor = Jwts.builder().issuer("otro").subject("x").expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(clave).compact();
        assertThatThrownBy(() -> jwt.validarToken(otroEmisor)).isInstanceOf(IncorrectClaimException.class);

        String sinFirma = Jwts.builder().issuer(JwtService.EMISOR).subject("x").compact();
        assertThatThrownBy(() -> jwt.validarToken(sinFirma)).isInstanceOf(JwtException.class);
        assertThatThrownBy(() -> jwt.validarToken("abc.def.ghi")).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Error: token válido pero sin uid o sin rol")
    void sinUidORol() {
        var clave = Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8));
        String sinRol = Jwts.builder().issuer(JwtService.EMISOR).subject("x").claim("uid", 1)
                .expiration(Date.from(Instant.now().plusSeconds(60))).signWith(clave).compact();
        String sinUid = Jwts.builder().issuer(JwtService.EMISOR).subject("x").claim("rol", "ADMIN")
                .expiration(Date.from(Instant.now().plusSeconds(60))).signWith(clave).compact();
        assertThatThrownBy(() -> jwt.leerUsuario(sinRol)).isInstanceOf(JwtException.class);
        assertThatThrownBy(() -> jwt.leerUsuario(sinUid)).isInstanceOf(JwtException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"corta", "clave-de-31-caracteres-xxxxxxxx"})
    @DisplayName("Fail-fast: no arranca con clave vacía o de menos de 32 caracteres")
    void claveDebil(String secreto) {
        assertThatThrownBy(() -> new JwtService(secreto, 60)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Fail-fast: expiración menor o igual a 0")
    void expiracionInvalida() {
        assertThatThrownBy(() -> new JwtService(SECRETO, 0)).isInstanceOf(IllegalStateException.class);
    }
}
