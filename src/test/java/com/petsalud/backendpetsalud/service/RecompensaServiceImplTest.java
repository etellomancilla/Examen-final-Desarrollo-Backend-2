package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.dto.SaldoPuntos;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.TipoMovimientoPuntos;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RecompensaService - acumulación, saldo y canje de puntos")
class RecompensaServiceImplTest {

    @Mock private RecompensaRepository recompensaRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @InjectMocks private RecompensaServiceImpl recompensaService;

    private Recompensa movimiento(int puntos, TipoMovimientoPuntos tipo) {
        return Recompensa.builder().puntos(puntos).tipo(tipo).usuario(DatosPrueba.cliente()).build();
    }

    private void clienteConMovimientos(Recompensa... movimientos) {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(DatosPrueba.cliente()));
        when(recompensaRepository.findByUsuarioId(1L)).thenReturn(List.of(movimientos));
    }

    @Test
    @DisplayName("Bonificar suma puntos como ACUMULACION con usuario y fecha")
    void agregar() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(DatosPrueba.cliente()));
        when(recompensaRepository.save(any(Recompensa.class))).thenAnswer(inv -> inv.getArgument(0));

        Recompensa r = recompensaService.agregarRecompensa(1L,
                Recompensa.builder().puntos(50).tipo(TipoMovimientoPuntos.CANJE).build());

        assertThat(r.getTipo()).isEqualTo(TipoMovimientoPuntos.ACUMULACION); // el cliente no puede forzar el tipo
        assertThat(r.getUsuario().getEmail()).isEqualTo(DatosPrueba.EMAIL_CLIENTE);
        assertThat(r.getFecha()).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -10})
    @DisplayName("Error: bonificar 0 o puntos negativos")
    void agregarPuntosInvalidos(int puntos) {
        assertThatThrownBy(() -> recompensaService.agregarRecompensa(1L, Recompensa.builder().puntos(puntos).build()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> recompensaService.agregarRecompensa(1L, new Recompensa()))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(recompensaRepository);
    }

    @Test
    @DisplayName("Error: bonificar a un usuario inexistente")
    void agregarUsuarioInexistente() {
        when(usuarioRepository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> recompensaService.agregarRecompensa(9L, Recompensa.builder().puntos(10).build()))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("El saldo resta los canjes a los puntos acumulados")
    void saldo() {
        clienteConMovimientos(movimiento(300, TipoMovimientoPuntos.ACUMULACION),
                movimiento(50, TipoMovimientoPuntos.ACUMULACION),
                movimiento(100, TipoMovimientoPuntos.CANJE),
                Recompensa.builder().puntos(null).build());

        SaldoPuntos saldo = recompensaService.consultarSaldo(1L);

        assertThat(saldo).isEqualTo(new SaldoPuntos(1L, 350, 100, 250));
    }

    @Test
    @DisplayName("Canjear registra un movimiento CANJE cuando el saldo alcanza")
    void canjear() {
        clienteConMovimientos(movimiento(300, TipoMovimientoPuntos.ACUMULACION));
        when(recompensaRepository.save(any(Recompensa.class))).thenAnswer(inv -> inv.getArgument(0));

        Recompensa canje = recompensaService.canjearPuntos(1L, 120, "Descuento en consulta");

        ArgumentCaptor<Recompensa> captor = ArgumentCaptor.forClass(Recompensa.class);
        verify(recompensaRepository).save(captor.capture());
        assertThat(captor.getValue().getTipo()).isEqualTo(TipoMovimientoPuntos.CANJE);
        assertThat(captor.getValue().getPuntos()).isEqualTo(120);
        assertThat(canje.getDescripcion()).isEqualTo("Descuento en consulta");
    }

    @Test
    @DisplayName("Se puede canjear exactamente todo el saldo; sin descripción usa un texto por defecto")
    void canjearTodoElSaldo() {
        clienteConMovimientos(movimiento(100, TipoMovimientoPuntos.ACUMULACION));
        when(recompensaRepository.save(any(Recompensa.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(recompensaService.canjearPuntos(1L, 100, " ").getDescripcion()).isEqualTo("Canje de puntos");
    }

    @Test
    @DisplayName("Error: canjear más puntos que el saldo -> IllegalStateException (409) y no se guarda nada")
    void saldoInsuficiente() {
        clienteConMovimientos(movimiento(100, TipoMovimientoPuntos.ACUMULACION), movimiento(80, TipoMovimientoPuntos.CANJE));

        assertThatThrownBy(() -> recompensaService.canjearPuntos(1L, 21, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tiene 20 puntos");
        verify(recompensaRepository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -5})
    @DisplayName("Error: canjear 0 o puntos negativos")
    void canjePuntosInvalidos(int puntos) {
        assertThatThrownBy(() -> recompensaService.canjearPuntos(1L, puntos, null))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(recompensaRepository, usuarioRepository);
    }

    @Test
    @DisplayName("Error: saldo o canje de un usuario inexistente")
    void usuarioInexistente() {
        when(usuarioRepository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> recompensaService.consultarSaldo(9L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> recompensaService.canjearPuntos(9L, 10, null)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("Listados, consulta por id y eliminación (error si no existe)")
    void consultasYEliminacion() {
        Recompensa r = Recompensa.builder().id(1L).puntos(10).build();
        when(recompensaRepository.findByUsuarioId(1L)).thenReturn(List.of(r));
        when(recompensaRepository.findAll()).thenReturn(List.of(r));
        when(recompensaRepository.findById(1L)).thenReturn(Optional.of(r));
        when(recompensaRepository.existsById(1L)).thenReturn(true);
        when(recompensaRepository.existsById(2L)).thenReturn(false);

        assertThat(recompensaService.listarRecompensasPorUsuario(1L)).containsExactly(r);
        assertThat(recompensaService.listarTodas()).containsExactly(r);
        assertThat(recompensaService.obtenerRecompensaPorId(1L)).contains(r);
        recompensaService.eliminarRecompensa(1L);
        verify(recompensaRepository).deleteById(1L);
        assertThatThrownBy(() -> recompensaService.eliminarRecompensa(2L)).isInstanceOf(RecursoNoEncontradoException.class);
    }
}
