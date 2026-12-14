package com.petsalud.common.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("GlobalExceptionHandler - errores uniformes")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler h = new GlobalExceptionHandler();

    @Test
    @DisplayName("Cada excepción se traduce a su código HTTP con un ErrorResponse")
    void codigos() {
        assertThat(h.noEncontrado(new RecursoNoEncontradoException("Cita no encontrada")).getBody())
                .extracting(ErrorResponse::status, ErrorResponse::mensaje).containsExactly(404, "Cita no encontrada");
        assertThat(h.solicitudInvalida(new IllegalArgumentException("motivo vacío")).getStatusCode().value()).isEqualTo(400);
        assertThat(h.solicitudInvalida(new HttpMessageNotReadableException("x", new MockHttpInputMessage(new byte[0])))
                .getBody().mensaje()).contains("JSON");
        assertThat(h.conflicto(new IllegalStateException("choque")).getStatusCode().value()).isEqualTo(409);
        assertThat(h.modificacionConcurrente(new OptimisticLockingFailureException("version")).getBody())
                .extracting(ErrorResponse::status, ErrorResponse::mensaje)
                .containsExactly(409, "El registro fue modificado por otra operación al mismo tiempo. Intente nuevamente");
        assertThat(h.autenticacionFallida(new BadCredentialsException("x")).getBody().mensaje()).isEqualTo("Credenciales inválidas");
        assertThat(h.accesoDenegado(new AccessDeniedException("no")).getStatusCode().value()).isEqualTo(403);
        assertThat(h.servicioNoDisponible(new ServicioNoDisponibleException("ms-x no responde", null)).getBody())
                .extracting(ErrorResponse::status, ErrorResponse::error).containsExactly(503, "Service Unavailable");
    }
}
