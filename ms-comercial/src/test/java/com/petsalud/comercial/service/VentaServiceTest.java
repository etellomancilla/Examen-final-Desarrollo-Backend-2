package com.petsalud.comercial.service;

import com.petsalud.comercial.Datos;
import com.petsalud.comercial.cliente.FidelizacionCliente;
import com.petsalud.comercial.cliente.UsuariosCliente;
import com.petsalud.comercial.dto.UsuarioResumen;
import com.petsalud.comercial.dto.VentaRequest;
import com.petsalud.comercial.dto.VentaRequest.Item;
import com.petsalud.comercial.entity.Inventario;
import com.petsalud.comercial.entity.Producto;
import com.petsalud.comercial.entity.Venta;
import com.petsalud.comercial.repository.InventarioRepository;
import com.petsalud.comercial.repository.VentaRepository;
import com.petsalud.common.pruebas.ComoUsuarioFactory;
import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.common.web.ServicioNoDisponibleException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("VentaService - ventas atómicas por sucursal y puntos de fidelización")
class VentaServiceTest {

    @Mock private VentaRepository ventas;
    @Mock private InventarioRepository inventarios;
    @Mock private InventarioService inventarioService;
    @Mock private CatalogoService catalogo;
    @Mock private UsuariosCliente usuarios;
    @Mock private FidelizacionCliente fidelizacion;
    @Mock private TransactionTemplate transaccion;
    private VentaService service;

    private Inventario alimento;
    private Inventario pipeta;

    @BeforeEach
    void preparar() {
        service = new VentaService(ventas, inventarios, inventarioService, catalogo, usuarios, fidelizacion, transaccion, Datos.reloj());
        when(transaccion.execute(any())).thenAnswer(i -> ((TransactionCallback<?>) i.getArgument(0)).doInTransaction(null));
        when(catalogo.sucursal(1L)).thenReturn(Datos.centro());
        alimento = Datos.inventario(1L, Datos.alimento(), 10);
        pipeta = Datos.inventario(2L, Datos.pipeta(), 3);
        when(inventarios.findBySucursal_IdAndProducto_IdIn(eq(1L), anyCollection())).thenReturn(List.of(alimento, pipeta));
        when(inventarios.save(any(Inventario.class))).thenAnswer(i -> i.getArgument(0));
        when(ventas.save(any(Venta.class))).thenAnswer(i -> {
            Venta v = i.getArgument(0);
            if (v.getId() == null) {
                v.setId(12L);
            }
            return v;
        });
        ComoUsuarioFactory.iniciarSesion(5L, "CLIENTE");
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("CLIENTE compra para sí mismo (se ignora otro clienteId), se descuenta stock y se acreditan los puntos")
    void compraCliente() {
        Venta v = service.registrar(new VentaRequest(99L, 1L, List.of(new Item(1L, 2), new Item(3L, 1), new Item(1L, 1))));

        assertThat(v.getClienteId()).isEqualTo(5L);
        assertThat(v.getRegistradaPor()).isEqualTo(5L);
        assertThat(v.getDetalles()).hasSize(2);
        assertThat(v.getTotal()).isEqualByComparingTo("60960");
        assertThat(v.getPuntosGanados()).isEqualTo(60);
        assertThat(v.isPuntosAcreditados()).isTrue();
        assertThat(v.getFecha()).isEqualTo(Datos.AHORA);
        assertThat(alimento.getStock()).isEqualTo(7);
        assertThat(pipeta.getStock()).isEqualTo(2);
        verify(inventarioService, times(2)).verificarReposicion(any());
        verify(fidelizacion).acreditarPuntos(5L, 60, "Puntos por compra #12", "venta-12");
        verifyNoInteractions(usuarios);
    }

    @Test
    @DisplayName("Todo o nada: si un producto no tiene stock suficiente no se descuenta ninguno -> 409")
    void atomica() {
        assertThatThrownBy(() -> service.registrar(new VentaRequest(null, 1L, List.of(new Item(1L, 2), new Item(3L, 4)))))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("disponible: 3");
        assertThat(alimento.getStock()).isEqualTo(10);
        verify(inventarios, never()).save(any());
        verify(ventas, never()).save(any());
    }

    @Test
    @DisplayName("Producto que no se vende en la sucursal -> 404; producto desactivado -> 400")
    void productoNoDisponible() {
        assertThatThrownBy(() -> service.registrar(new VentaRequest(null, 1L, List.of(new Item(7L, 1)))))
                .isInstanceOf(RecursoNoEncontradoException.class);
        Producto inactivo = Datos.alimento();
        inactivo.setActivo(false);
        alimento.setProducto(inactivo);
        assertThatThrownBy(() -> service.registrar(new VentaRequest(null, 1L, List.of(new Item(1L, 1)))))
                .hasMessageContaining("ya no está disponible");
    }

    @Test
    @DisplayName("Solicitud inválida: sin sucursal, sin ítems o cantidades no positivas -> 400")
    void validaciones() {
        assertThatThrownBy(() -> service.registrar(new VentaRequest(null, null, List.of(new Item(1L, 1))))).hasMessageContaining("sucursalId");
        assertThatThrownBy(() -> service.registrar(new VentaRequest(null, 1L, List.of()))).hasMessageContaining("al menos un producto");
        assertThatThrownBy(() -> service.registrar(new VentaRequest(null, 1L, null))).hasMessageContaining("al menos un producto");
        assertThatThrownBy(() -> service.registrar(new VentaRequest(null, 1L, List.of(new Item(1L, 0))))).hasMessageContaining("mayor a 0");
        assertThatThrownBy(() -> service.registrar(new VentaRequest(null, 1L, List.of(new Item(null, 1))))).hasMessageContaining("productoId");
        verifyNoInteractions(transaccion);
    }

    @Test
    @DisplayName("Recepción registra la venta de un cliente activo validado en ms-usuarios")
    void recepcion() {
        ComoUsuarioFactory.iniciarSesion(3L, "RECEPCIONISTA");
        when(usuarios.usuario(6L)).thenReturn(new UsuarioResumen(6L, "pedro@mail.cl", "Pedro", "G", "CLIENTE", true, false));
        Venta v = service.registrar(new VentaRequest(6L, 1L, List.of(new Item(1L, 1))));
        assertThat(v.getClienteId()).isEqualTo(6L);
        assertThat(v.getRegistradaPor()).isEqualTo(3L);
    }

    @Test
    @DisplayName("Recepción: sin clienteId, comprador no cliente o inactivo -> 400; ms-usuarios caído -> 503")
    void recepcionInvalida() {
        ComoUsuarioFactory.iniciarSesion(3L, "RECEPCIONISTA");
        assertThatThrownBy(() -> service.registrar(new VentaRequest(null, 1L, List.of(new Item(1L, 1))))).hasMessageContaining("clienteId");
        when(usuarios.usuario(2L)).thenReturn(new UsuarioResumen(2L, "vet@petsalud.cl", "C", "R", "VETERINARIO", true, false));
        assertThatThrownBy(() -> service.registrar(new VentaRequest(2L, 1L, List.of(new Item(1L, 1))))).hasMessageContaining("cliente activo");
        when(usuarios.usuario(7L)).thenReturn(new UsuarioResumen(7L, "x@mail.cl", "X", "Y", "CLIENTE", false, false));
        assertThatThrownBy(() -> service.registrar(new VentaRequest(7L, 1L, List.of(new Item(1L, 1))))).hasMessageContaining("cliente activo");
        when(usuarios.usuario(8L)).thenThrow(new ServicioNoDisponibleException("ms-usuarios no disponible", null));
        assertThatThrownBy(() -> service.registrar(new VentaRequest(8L, 1L, List.of(new Item(1L, 1))))).isInstanceOf(ServicioNoDisponibleException.class);
        verifyNoInteractions(transaccion);
    }

    @Test
    @DisplayName("Sin sesión no se puede vender")
    void sinSesion() {
        SecurityContextHolder.clearContext();
        assertThatThrownBy(() -> service.registrar(new VentaRequest(5L, 1L, List.of(new Item(1L, 1))))).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Si ms-fidelizacion está caído la venta igual se registra y los puntos quedan pendientes; el reintento los acredita")
    void resilienciaPuntos() {
        doThrow(new ServicioNoDisponibleException("caído", null)).when(fidelizacion).acreditarPuntos(any(), anyInt(), any(), any());
        Venta v = service.registrar(new VentaRequest(null, 1L, List.of(new Item(1L, 1))));
        assertThat(v.isPuntosAcreditados()).isFalse();
        assertThat(v.getPuntosGanados()).isEqualTo(15);

        reset(fidelizacion);
        Venta sinPuntos = Datos.venta(13L, 6L);
        sinPuntos.setPuntosGanados(0);
        when(ventas.findByPuntosAcreditadosFalseAndPuntosGanadosGreaterThan(0)).thenReturn(List.of(v));
        assertThat(service.reintentarPuntosPendientes()).isEqualTo(1);
        assertThat(v.isPuntosAcreditados()).isTrue();
        assertThat(service.acreditarPuntos(v)).isFalse();
        assertThat(service.acreditarPuntos(sinPuntos)).isFalse();
        when(ventas.findByPuntosAcreditadosFalseAndPuntosGanadosGreaterThan(0)).thenReturn(List.of());
        assertThat(service.reintentarPuntosPendientes()).isZero();
    }

    @Test
    @DisplayName("Un CLIENTE solo ve sus compras -> 403 en las ajenas; inexistente -> 404")
    void consultas() {
        when(ventas.findById(12L)).thenReturn(Optional.of(Datos.venta(12L, 5L)));
        when(ventas.findById(13L)).thenReturn(Optional.of(Datos.venta(13L, 6L)));
        when(ventas.findById(99L)).thenReturn(Optional.empty());
        when(ventas.findByClienteIdOrderByFechaDesc(5L)).thenReturn(List.of(Datos.venta(12L, 5L)));
        assertThat(service.obtener(12L).getId()).isEqualTo(12L);
        assertThatThrownBy(() -> service.obtener(13L)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.obtener(99L)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThat(service.deCliente(5L)).hasSize(1);
        assertThatThrownBy(() -> service.deCliente(6L)).isInstanceOf(AccessDeniedException.class);
        when(ventas.findAllByOrderByFechaDesc()).thenReturn(List.of());
        assertThat(service.todas()).isEmpty();
    }
}
