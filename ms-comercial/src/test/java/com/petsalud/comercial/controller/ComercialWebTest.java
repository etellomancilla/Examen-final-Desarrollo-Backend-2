package com.petsalud.comercial.controller;

import com.petsalud.comercial.Datos;
import com.petsalud.comercial.dto.reportes.ProductoVendido;
import com.petsalud.comercial.dto.reportes.VentasPorCategoria;
import com.petsalud.comercial.dto.reportes.VentasPorMes;
import com.petsalud.comercial.dto.reportes.VentasPorSucursal;
import com.petsalud.comercial.entity.*;
import com.petsalud.comercial.hateoas.ComercialAssembler;
import com.petsalud.comercial.security.SecurityConfig;
import com.petsalud.comercial.service.CatalogoService;
import com.petsalud.comercial.service.InventarioService;
import com.petsalud.comercial.service.ReporteService;
import com.petsalud.comercial.service.VentaService;
import com.petsalud.common.pruebas.ComoUsuario;
import com.petsalud.common.seguridad.JwtService;
import com.petsalud.common.seguridad.RespuestasSeguridadJson;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {ProductoController.class, SucursalController.class, InventarioController.class,
        PedidoController.class, VentaController.class, ReporteController.class})
@Import({SecurityConfig.class, JwtService.class, RespuestasSeguridadJson.class, ComercialAssembler.class})
@DisplayName("ms-comercial: catálogo público, seguridad por rol y enlaces HATEOAS")
class ComercialWebTest {

    private static final String VENTA_JSON = "{\"sucursalId\":1,\"items\":[{\"productoId\":1,\"cantidad\":2}]}";

    @Autowired private MockMvc mvc;
    @MockBean private CatalogoService catalogo;
    @MockBean private InventarioService inventario;
    @MockBean private VentaService ventas;
    @MockBean private ReporteService reportes;

    @Nested
    @DisplayName("Catálogo y sucursales")
    class Catalogo {
        @Test
        @DisplayName("Sin sesión se ve el catálogo y las sucursales, sin acciones de gestión ni stock")
        void publico() throws Exception {
            when(catalogo.productos(null)).thenReturn(List.of(Datos.alimento()));
            when(catalogo.sucursales()).thenReturn(List.of(Datos.centro()));
            when(catalogo.sucursal(1L)).thenReturn(Datos.centro());
            mvc.perform(get("/api/productos")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.productos[0].nombre").value("Alimento Premium 3 kg"))
                    .andExpect(jsonPath("$._embedded.productos[0]._links.stock-por-sucursal").doesNotExist())
                    .andExpect(jsonPath("$._embedded.productos[0]._links.actualizar").doesNotExist());
            mvc.perform(get("/api/sucursales")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.sucursales[0]._links.inventario").doesNotExist());
            mvc.perform(get("/api/sucursales/1")).andExpect(status().isOk());
            mvc.perform(get("/api/productos").param("categoria", "JUGUETES")).andExpect(status().isBadRequest());
            mvc.perform(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
        }

        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("CLIENTE ve el stock por sucursal y puede comprar, pero no gestiona productos")
        void cliente() throws Exception {
            when(catalogo.producto(1L)).thenReturn(Datos.alimento());
            mvc.perform(get("/api/productos/1")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._links.stock-por-sucursal.href").value("http://localhost/api/inventario/producto/1"))
                    .andExpect(jsonPath("$._links.comprar.href").value("http://localhost/api/ventas"))
                    .andExpect(jsonPath("$._links.desactivar").doesNotExist());
            mvc.perform(delete("/api/productos/1")).andExpect(status().isForbidden());
            mvc.perform(get("/api/proveedores")).andExpect(status().isForbidden());
        }

        @Test
        @ComoUsuario(id = 4, rol = "ENCARGADO_INVENTARIO")
        @DisplayName("ENCARGADO_INVENTARIO crea, actualiza y desactiva productos; ve proveedores")
        void gestion() throws Exception {
            Producto p = Datos.pipeta();
            when(catalogo.crear(any())).thenReturn(p);
            when(catalogo.actualizar(eq(3L), any())).thenReturn(p);
            Producto inactivo = Datos.pipeta();
            inactivo.setActivo(false);
            when(catalogo.desactivar(3L)).thenReturn(inactivo);
            when(catalogo.proveedores()).thenReturn(List.of(Datos.proveedor()));
            when(catalogo.sucursal(1L)).thenReturn(Datos.centro());
            String json = "{\"nombre\":\"Pipeta\",\"categoria\":\"MEDICAMENTOS\",\"precio\":12990,\"proveedorId\":1}";
            mvc.perform(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isCreated())
                    .andExpect(header().string("Location", endsWith("/api/productos/3")))
                    .andExpect(jsonPath("$._links.desactivar").exists());
            mvc.perform(put("/api/productos/3").contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isOk());
            mvc.perform(delete("/api/productos/3")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.activo").value(false)).andExpect(jsonPath("$._links.desactivar").doesNotExist());
            mvc.perform(get("/api/proveedores")).andExpect(status().isOk()).andExpect(jsonPath("$._embedded.proveedores[0].nombre").value("VetFarma"));
            mvc.perform(get("/api/sucursales/1")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._links.inventario.href").value("http://localhost/api/inventario/sucursal/1"));
        }
    }

    @Nested
    @DisplayName("Inventario y pedidos")
    class InventarioYPedidos {
        @Test
        @ComoUsuario(id = 4, rol = "ENCARGADO_INVENTARIO")
        @DisplayName("Alertas: un registro bajo el umbral enlaza a los pedidos pendientes; ajustes y umbral")
        void alertas() throws Exception {
            Inventario bajo = Datos.inventario(1L, Datos.alimento(), 5);
            when(inventario.alertas()).thenReturn(List.of(bajo));
            when(inventario.ajustar(eq(1L), any())).thenReturn(bajo);
            when(inventario.configurarUmbral(eq(1L), any())).thenReturn(Datos.inventario(1L, Datos.alimento(), 20));
            when(inventario.obtener(1L)).thenReturn(bajo);
            when(inventario.deSucursal(1L)).thenReturn(List.of(bajo));
            when(inventario.registrar(any())).thenReturn(bajo);
            mvc.perform(get("/api/inventario/alertas")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.inventarios[0].bajoUmbral").value(true))
                    .andExpect(jsonPath("$._embedded.inventarios[0]._links.pedidos-pendientes.href").value("http://localhost/api/pedidos?estado=PENDIENTE"))
                    .andExpect(jsonPath("$._links.pedidos").exists());
            mvc.perform(put("/api/inventario/1/ajuste").contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\":-2,\"motivo\":\"Vencidos\"}"))
                    .andExpect(status().isOk());
            mvc.perform(put("/api/inventario/1/umbral").contentType(MediaType.APPLICATION_JSON).content("{\"umbralMinimo\":5,\"cantidadReposicion\":20}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$._links.pedidos-pendientes").doesNotExist());
            mvc.perform(get("/api/inventario/1")).andExpect(status().isOk());
            mvc.perform(get("/api/inventario/sucursal/1")).andExpect(status().isOk());
            mvc.perform(post("/api/inventario").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"productoId\":1,\"sucursalId\":1,\"stock\":5,\"umbralMinimo\":8,\"cantidadReposicion\":25}"))
                    .andExpect(status().isCreated());
        }

        @Test
        @ComoUsuario(id = 4, rol = "ENCARGADO_INVENTARIO")
        @DisplayName("Pedido pendiente ofrece recibir y cancelar; recibido ya no; repetir la recepción -> 409")
        void pedidos() throws Exception {
            when(inventario.pedidos(EstadoPedido.PENDIENTE)).thenReturn(List.of(Datos.pedido(1L, EstadoPedido.PENDIENTE)));
            when(inventario.pedido(1L)).thenReturn(Datos.pedido(1L, EstadoPedido.PENDIENTE));
            when(inventario.recibir(1L)).thenReturn(Datos.pedido(1L, EstadoPedido.RECIBIDO));
            when(inventario.cancelarPedido(2L)).thenReturn(Datos.pedido(2L, EstadoPedido.CANCELADO));
            when(inventario.crearPedido(any())).thenReturn(Datos.pedido(3L, EstadoPedido.PENDIENTE));
            when(inventario.recibir(9L)).thenThrow(new IllegalStateException("El pedido ya está RECIBIDO"));
            mvc.perform(get("/api/pedidos").param("estado", "PENDIENTE")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.pedidos[0]._links.recibir.href").value("http://localhost/api/pedidos/1/recepcion"))
                    .andExpect(jsonPath("$._embedded.pedidos[0]._links.cancelar").exists())
                    .andExpect(jsonPath("$._links.alertas-stock").exists());
            mvc.perform(get("/api/pedidos/1")).andExpect(status().isOk());
            mvc.perform(put("/api/pedidos/1/recepcion")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.estado").value("RECIBIDO")).andExpect(jsonPath("$._links.recibir").doesNotExist());
            mvc.perform(delete("/api/pedidos/2")).andExpect(status().isOk());
            mvc.perform(post("/api/pedidos").contentType(MediaType.APPLICATION_JSON).content("{\"productoId\":1,\"sucursalId\":1,\"cantidad\":15}"))
                    .andExpect(status().isCreated());
            mvc.perform(put("/api/pedidos/9/recepcion")).andExpect(status().isConflict());
        }

        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("CLIENTE consulta en qué sucursal hay stock, pero no ve alertas, pedidos ni el inventario de una sucursal")
        void cliente() throws Exception {
            when(inventario.deProducto(1L)).thenReturn(List.of(Datos.inventario(1L, Datos.alimento(), 12)));
            mvc.perform(get("/api/inventario/producto/1")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.inventarios[0].stock").value(12))
                    .andExpect(jsonPath("$._embedded.inventarios[0]._links.ajustar-stock").doesNotExist());
            mvc.perform(get("/api/inventario/alertas")).andExpect(status().isForbidden());
            mvc.perform(get("/api/inventario/sucursal/1")).andExpect(status().isForbidden());
            mvc.perform(get("/api/pedidos")).andExpect(status().isForbidden());
        }
    }

    @Nested
    @DisplayName("Ventas y reportes")
    class VentasYReportes {
        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("CLIENTE compra -> 201 con enlaces a sus compras y a su saldo de puntos")
        void compra() throws Exception {
            Venta v = Datos.venta(12L, 5L);
            v.setPuntosAcreditados(true);
            when(ventas.registrar(any())).thenReturn(v);
            mvc.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content(VENTA_JSON))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", endsWith("/api/ventas/12")))
                    .andExpect(jsonPath("$.total").value(31980))
                    .andExpect(jsonPath("$.puntosGanados").value(31))
                    .andExpect(jsonPath("$.detalles[0].subtotal").value(31980))
                    .andExpect(jsonPath("$._links.compras-cliente.href").value("http://localhost/api/ventas/cliente/5"))
                    .andExpect(jsonPath("$._links.puntos-cliente.href").value("http://localhost/api/recompensas/usuario/5/saldo"))
                    .andExpect(jsonPath("$._links.ventas").doesNotExist());
            mvc.perform(get("/api/ventas")).andExpect(status().isForbidden());
            mvc.perform(get("/api/reportes/ventas-por-mes")).andExpect(status().isForbidden());
        }

        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("Stock insuficiente -> 409; compra simultánea del mismo stock (control optimista) -> 409")
        void conflictos() throws Exception {
            when(ventas.registrar(any())).thenThrow(new IllegalStateException("Stock insuficiente de Alimento"))
                    .thenThrow(new ObjectOptimisticLockingFailureException(Inventario.class, 1L));
            mvc.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content(VENTA_JSON))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.mensaje").value("Stock insuficiente de Alimento"));
            mvc.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content(VENTA_JSON))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.containsString("Intente nuevamente")));
        }

        @Test
        @ComoUsuario(id = 3, rol = "RECEPCIONISTA")
        @DisplayName("RECEPCIONISTA lista ventas y consulta las de un cliente; no ve reportes")
        void recepcion() throws Exception {
            when(ventas.todas()).thenReturn(List.of(Datos.venta(12L, 5L)));
            when(ventas.deCliente(5L)).thenReturn(List.of(Datos.venta(12L, 5L)));
            when(ventas.obtener(12L)).thenReturn(Datos.venta(12L, 5L));
            mvc.perform(get("/api/ventas")).andExpect(status().isOk()).andExpect(jsonPath("$._embedded.ventas[0]._links.ventas").exists());
            mvc.perform(get("/api/ventas/cliente/5")).andExpect(status().isOk());
            mvc.perform(get("/api/ventas/12")).andExpect(status().isOk());
            mvc.perform(get("/api/reportes/productos-mas-vendidos")).andExpect(status().isForbidden());
        }

        @Test
        @ComoUsuario(id = 1, rol = "ADMIN")
        @DisplayName("ADMIN consulta los reportes de demanda y tendencias")
        void reportes() throws Exception {
            when(reportes.productosMasVendidos(5)).thenReturn(List.of(new ProductoVendido(1L, "Alimento", CategoriaProducto.ALIMENTOS, 9L, BigDecimal.valueOf(143910))));
            when(reportes.ventasPorMes()).thenReturn(List.of(new VentasPorMes(2026, 12, 3L, BigDecimal.TEN)));
            when(reportes.ventasPorSucursal()).thenReturn(List.of(new VentasPorSucursal(1L, "Centro", 3L, BigDecimal.TEN)));
            when(reportes.ventasPorCategoria()).thenReturn(List.of(new VentasPorCategoria(CategoriaProducto.ALIMENTOS, 3L, BigDecimal.TEN)));
            mvc.perform(get("/api/reportes/productos-mas-vendidos").param("limite", "5")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.productos[0].unidades").value(9))
                    .andExpect(jsonPath("$._links.servicios-mas-solicitados.href").value("http://localhost/api/reportes/servicios-mas-solicitados"));
            mvc.perform(get("/api/reportes/ventas-por-mes")).andExpect(status().isOk()).andExpect(jsonPath("$._embedded.meses[0].mes").value(12));
            mvc.perform(get("/api/reportes/ventas-por-sucursal")).andExpect(status().isOk()).andExpect(jsonPath("$._embedded.sucursales[0].ventas").value(3));
            mvc.perform(get("/api/reportes/ventas-por-categoria")).andExpect(status().isOk()).andExpect(jsonPath("$._embedded.categorias[0].categoria").value("ALIMENTOS"));
        }

        @Test
        @ComoUsuario(id = 2, rol = "VETERINARIO")
        @DisplayName("VETERINARIO no registra ventas ni gestiona inventario")
        void veterinario() throws Exception {
            mvc.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content(VENTA_JSON)).andExpect(status().isForbidden());
            mvc.perform(get("/api/ventas/cliente/5")).andExpect(status().isForbidden());
            mvc.perform(get("/api/pedidos")).andExpect(status().isForbidden());
            verifyNoInteractions(ventas, inventario);
        }
    }
}
