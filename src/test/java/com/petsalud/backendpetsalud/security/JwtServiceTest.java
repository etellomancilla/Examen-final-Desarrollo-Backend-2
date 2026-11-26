package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.DatosPrueba;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.IncorrectClaimException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.*;

@DisplayName("JwtService - emisión y validación de tokens")
class JwtServiceTest {

    private static final String SECRETO = "clave-de-pruebas-petsalud-0123456789-abcdefghijklmnop";
    private final JwtService jwtService = new JwtService(SECRETO, 60);
    private final UsuarioDetails vet = new UsuarioDetails(DatosPrueba.veterinario());

    @Test
    @DisplayName("Genera un token con sub=email, rol, emisor, jti, iat y exp a 60 minutos")
    void generaTokenConClaims() {
        Claims claims = jwtService.validarToken(jwtService.generarToken(vet));

        assertThat(claims.getSubject()).isEqualTo(DatosPrueba.EMAIL_VETERINARIO);
        assertThat(claims.get("rol", String.class)).isEqualTo("VETERINARIO");
        assertThat(claims.getIssuer()).isEqualTo(JwtService.EMISOR);
        assertThat(claims.getId()).isNotBlank();
        assertThat(claims.getExpiration().getTime() - claims.getIssuedAt().getTime()).isEqualTo(3_600_000L);
        assertThat(jwtService.getVigenciaSegundos()).isEqualTo(3600);
        String header = new String(java.util.Base64.getUrlDecoder().decode(jwtService.generarToken(vet).split("\\.")[0]), StandardCharsets.UTF_8);
        assertThat(header).contains("\"alg\":\"HS256\"");
    }

    @Test
    @DisplayName("El token no contiene la contraseña ni su hash")
    void tokenSinPassword() {
        String token = jwtService.generarToken(vet);
        String payload = new String(java.util.Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        assertThat(payload).doesNotContain("password").doesNotContain("hash");
        assertThat(jwtService.extraerEmail(token)).isEqualTo(DatosPrueba.EMAIL_VETERINARIO);
    }

    @Test
    @DisplayName("Cada token es único (jti distinto) aunque sea del mismo usuario")
    void tokensUnicos() {
        assertThat(jwtService.generarToken(vet)).isNotEqualTo(jwtService.generarToken(vet));
    }

    @Test
    @DisplayName("Error: token firmado con otra clave -> SignatureException")
    void otraClave() {
        String ajeno = new JwtService("otra-clave-totalmente-distinta-0123456789-xyz", 60).generarToken(vet);
        assertThatThrownBy(() -> jwtService.validarToken(ajeno)).isInstanceOf(SignatureException.class);
    }

    @Test
    @DisplayName("Error: token expirado -> ExpiredJwtException")
    void expirado() {
        Instant pasado = Instant.now().minusSeconds(600);
        String token = Jwts.builder().issuer(JwtService.EMISOR).subject("x@petsalud.cl")
                .issuedAt(Date.from(pasado)).expiration(Date.from(pasado.plusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8))).compact();
        assertThatThrownBy(() -> jwtService.validarToken(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    @DisplayName("Error: emisor distinto -> IncorrectClaimException")
    void emisorIncorrecto() {
        String token = Jwts.builder().issuer("otro-sistema").subject("x@petsalud.cl")
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8))).compact();
        assertThatThrownBy(() -> jwtService.validarToken(token)).isInstanceOf(IncorrectClaimException.class);
    }

    @Test
    @DisplayName("Error: token sin firma (alg=none) es rechazado")
    void sinFirma() {
        String sinFirma = Jwts.builder().issuer(JwtService.EMISOR).subject("x@petsalud.cl").compact();
        assertThatThrownBy(() -> jwtService.validarToken(sinFirma)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Error: texto que no es un JWT -> MalformedJwtException")
    void malFormado() {
        assertThatThrownBy(() -> jwtService.validarToken("abc.def.ghi")).isInstanceOf(MalformedJwtException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"corta", "clave-de-31-caracteres-xxxxxxxx"})
    @DisplayName("Fail-fast: no arranca con clave vacía o menor a 32 caracteres")
    void claveDebil(String secreto) {
        assertThatThrownBy(() -> new JwtService(secreto, 60))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("32 caracteres");
    }

    @Test
    @DisplayName("Fail-fast: expiración menor o igual a 0")
    void expiracionInvalida() {
        assertThatThrownBy(() -> new JwtService(SECRETO, 0)).isInstanceOf(IllegalStateException.class);
    }
}
