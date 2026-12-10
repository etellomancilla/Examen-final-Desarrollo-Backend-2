package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.service.VentaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(VentaController.class)
@DisplayName("Seguridad /api/ventas")
class VentaControllerSecurityTest extends SeguridadWebTestBase {

    @MockBean private VentaService ventaService;

    private Venta venta() {
        return Venta.builder().id(1L).usuario(DatosPrueba.cliente()).total(new BigDecimal("15990")).puntosGanados(15)
                .productos(List.of(DatosPrueba.producto(1L, "Alimento", "15990", 9))).build();
    }

    @Test
    @DisplayName("Sin autenticación -> 401")
    void anonimo() throws Exception {
        mockMvc.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content("{\"usuarioId\":1,\"productosIds\":[1]}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = DatosPrueba.EMAIL_CLIENTE, authorities = "CLIENTE")
    @DisplayName("CLIENTE compra a su nombre -> 201 con total, puntos y enlace a cada producto")
    void clienteCompra() throws Exception {
        when(ventaService.realizarVenta(eq(1L), anyList())).thenReturn(venta());

        mockMvc.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content("{\"usuarioId\":1,\"productosIds\":[1]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$._links.producto.href").value("http://localhost/api/productos/1"))
                .andExpect(jsonPath("$.total").value(15990))
                .andExpect(jsonPath("$.puntosGanados").value(15))
                .andExpect(jsonPath("$.productos[0].nombre").value("Alimento"));
    }

    @Test
    @WithMockUser(username = DatosPrueba.EMAIL_CLIENTE, authorities = "CLIENTE")
    @DisplayName("CLIENTE intenta comprar o ver ventas a nombre de OTRO cliente -> 403")
    void clienteAjeno() throws Exception {
        mockMvc.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content("{\"usuarioId\":2,\"productosIds\":[1]}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/ventas/usuario/2")).andExpect(status().isForbidden());
        verifyNoInteractions(ventaService);
    }

    @Test
    @WithMockUser(username = DatosPrueba.EMAIL_CLIENTE, authorities = "CLIENTE")
    @DisplayName("CLIENTE ve su historial -> 200; sin stock -> 409")
    void clienteHistorialYSinStock() throws Exception {
        when(ventaService.listarVentasPorUsuario(1L)).thenReturn(List.of(venta()));
        when(ventaService.realizarVenta(eq(1L), anyList()))
                .thenThrow(new IllegalStateException("El producto Collar no tiene stock suficiente"));

        mockMvc.perform(get("/api/ventas/usuario/1")).andExpect(status().isOk()).andExpect(jsonPath("$._embedded.ventas.length()").value(1));
        mockMvc.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content("{\"usuarioId\":1,\"productosIds\":[2]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El producto Collar no tiene stock suficiente"));
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    @DisplayName("VETERINARIO no registra ventas -> 403")
    void veterinarioNoVende() throws Exception {
        mockMvc.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content("{\"usuarioId\":1,\"productosIds\":[1]}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    @DisplayName("CLIENTE no lista todas las ventas de la clínica -> 403")
    void clienteNoListaTodo() throws Exception {
        mockMvc.perform(get("/api/ventas")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    @DisplayName("ADMIN lista todas las ventas y consulta por id -> 200 / 404")
    void adminListaTodo() throws Exception {
        when(ventaService.listarTodasLasVentas()).thenReturn(List.of(venta()));
        when(ventaService.obtenerVentaPorId(1L)).thenReturn(Optional.of(venta()));
        when(ventaService.obtenerVentaPorId(2L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/ventas")).andExpect(status().isOk());
        mockMvc.perform(get("/api/ventas/1")).andExpect(status().isOk());
        mockMvc.perform(get("/api/ventas/2")).andExpect(status().isNotFound());
    }
}
