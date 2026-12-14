package com.petsalud.fidelizacion.service;

import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.fidelizacion.cliente.UsuariosCliente;
import com.petsalud.fidelizacion.dto.SaldoPuntos;
import com.petsalud.fidelizacion.dto.UsuarioResumen;
import com.petsalud.fidelizacion.entity.OrigenPuntos;
import com.petsalud.fidelizacion.entity.Recompensa;
import com.petsalud.fidelizacion.entity.TipoMovimiento;
import com.petsalud.fidelizacion.repository.RecompensaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RecompensaService - acumulación idempotente, saldo, canje y bonificaciones")
class RecompensaServiceTest {

    @Mock private RecompensaRepository repo;
    @Mock private UsuariosCliente usuarios;
    @InjectMocks private RecompensaService service;

    private Recompensa mov(int puntos, TipoMovimiento tipo) {
        return Recompensa.builder().usuarioId(5L).puntos(puntos).tipo(tipo).build();
    }

    @Test
    @DisplayName("Acumula puntos por compra con su referencia")
    void acumular() {
        when(repo.findByReferencia("venta-12")).thenReturn(Optional.empty());
        when(repo.save(any(Recompensa.class))).thenAnswer(i -> i.getArgument(0));
        Recompensa r = service.acumular(5L, 31, OrigenPuntos.COMPRA, "Puntos por compra #12", "venta-12");
        assertThat(r.getTipo()).isEqualTo(TipoMovimiento.ACUMULACION);
        assertThat(r.getOrigen()).isEqualTo(OrigenPuntos.COMPRA);
        assertThat(r.getFecha()).isNotNull();
    }

    @Test
    @DisplayName("Idempotencia: si la misma venta se informa dos veces, los puntos no se duplican")
    void idempotente() {
        Recompensa existente = mov(31, TipoMovimiento.ACUMULACION);
        when(repo.findByReferencia("venta-12")).thenReturn(Optional.of(existente));
        assertThat(service.acumular(5L, 31, OrigenPuntos.COMPRA, "x", "venta-12")).isSameAs(existente);
        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("Sin origen queda como BONIFICACION; error con 0 puntos o sin cliente")
    void validaciones() {
        when(repo.save(any(Recompensa.class))).thenAnswer(i -> i.getArgument(0));
        assertThat(service.acumular(5L, 10, null, "x", null).getOrigen()).isEqualTo(OrigenPuntos.BONIFICACION);
        assertThatThrownBy(() -> service.acumular(5L, 0, OrigenPuntos.COMPRA, "x", null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.acumular(null, 5, OrigenPuntos.COMPRA, "x", null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Bonificación: valida en ms-usuarios que el cliente esté activo")
    void bonificar() {
        when(usuarios.obtener(5L)).thenReturn(new UsuarioResumen(5L, "ana@mail.cl", "Ana", "P", "CLIENTE", true, true));
        when(repo.save(any(Recompensa.class))).thenAnswer(i -> i.getArgument(0));
        assertThat(service.bonificar(5L, 200, null).getDescripcion()).isEqualTo("Bonificación");
        when(usuarios.obtener(6L)).thenReturn(new UsuarioResumen(6L, "x", "X", "Y", "CLIENTE", false, false));
        assertThatThrownBy(() -> service.bonificar(6L, 200, "x")).hasMessageContaining("no está activo");
        assertThatThrownBy(() -> service.bonificar(5L, null, "x")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Saldo = acumulados - canjeados; canjear registra un CANJE")
    void saldoYCanje() {
        when(repo.findByUsuarioIdOrderByFechaDesc(5L)).thenReturn(List.of(mov(300, TipoMovimiento.ACUMULACION),
                mov(50, TipoMovimiento.ACUMULACION), mov(100, TipoMovimiento.CANJE)));
        when(repo.save(any(Recompensa.class))).thenAnswer(i -> i.getArgument(0));
        assertThat(service.saldo(5L)).isEqualTo(new SaldoPuntos(5L, 350, 100, 250));
        Recompensa canje = service.canjear(5L, 250, " ");
        assertThat(canje.getTipo()).isEqualTo(TipoMovimiento.CANJE);
        assertThat(canje.getDescripcion()).isEqualTo("Canje de puntos");
        assertThat(service.canjear(5L, 10, "Descuento").getDescripcion()).isEqualTo("Descuento");
    }

    @Test
    @DisplayName("Error: canjear más que el saldo (409) o 0 puntos (400)")
    void canjeInvalido() {
        when(repo.findByUsuarioIdOrderByFechaDesc(5L)).thenReturn(List.of(mov(20, TipoMovimiento.ACUMULACION)));
        assertThatThrownBy(() -> service.canjear(5L, 21, null)).isInstanceOf(IllegalStateException.class).hasMessageContaining("tiene 20");
        assertThatThrownBy(() -> service.canjear(5L, 0, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.canjear(5L, null, null)).isInstanceOf(IllegalArgumentException.class);
        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("Listados y movimiento inexistente")
    void listados() {
        when(repo.findAll()).thenReturn(List.of(mov(1, TipoMovimiento.ACUMULACION)));
        when(repo.findByUsuarioIdOrderByFechaDesc(5L)).thenReturn(List.of());
        when(repo.findById(9L)).thenReturn(Optional.empty());
        assertThat(service.todos()).hasSize(1);
        assertThat(service.movimientos(5L)).isEmpty();
        assertThatThrownBy(() -> service.obtener(9L)).isInstanceOf(RecursoNoEncontradoException.class);
    }
}
