package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.service.NotificacionService;
import com.petsalud.backendpetsalud.service.ProductoService;
import com.petsalud.backendpetsalud.service.RecompensaService;
import com.petsalud.backendpetsalud.service.UsuarioService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Recursos administrativos: usuarios, inventario, notificaciones y recompensas. */
@WebMvcTest(controllers = {UsuarioController.class, ProductoController.class,
        NotificacionController.class, RecompensaController.class})
@DisplayName("Seguridad de recursos administrativos")
class AdministracionSecurityTest extends SeguridadWebTestBase {

    @MockBean private UsuarioService usuarioService;
    @MockBean private ProductoService productoService;
    @MockBean private NotificacionService notificacionService;
    @MockBean private RecompensaService recompensaService;

    @Nested
    @DisplayName("/api/usuarios")
    class Usuarios {
        @Test
        @WithMockUser(authorities = "CLIENTE")
        @DisplayName("CLIENTE y VETERINARIO no administran usuarios -> 403")
        void noAdmin() throws Exception {
            mockMvc.perform(get("/api/usuarios")).andExpect(status().isForbidden());
            mockMvc.perform(get("/api/usuarios/1")).andExpect(status().isForbidden());
            mockMvc.perform(delete("/api/usuarios/1")).andExpect(status().isForbidden());
            verifyNoInteractions(usuarioService);
        }

        @Test
        @WithMockUser(authorities = "VETERINARIO")
        @DisplayName("VETERINARIO no crea usuarios -> 403")
        void vetNoCrea() throws Exception {
            mockMvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isForbidden());
        }

        @Test
        @WithMockUser(authorities = "ADMIN")
        @DisplayName("ADMIN lista, consulta, crea veterinarios, actualiza y elimina -> 2xx")
        void admin() throws Exception {
            Usuario vet = DatosPrueba.veterinario();
            when(usuarioService.listarUsuarios()).thenReturn(List.of(vet));
            when(usuarioService.obtenerUsuarioPorId(10L)).thenReturn(Optional.of(vet));
            when(usuarioService.obtenerUsuarioPorId(11L)).thenReturn(Optional.empty());
            when(usuarioService.crearUsuarioConRol(any(Usuario.class))).thenReturn(vet);
            when(usuarioService.actualizarUsuario(eq(10L), any(Usuario.class))).thenReturn(vet);

            mockMvc.perform(get("/api/usuarios")).andExpect(status().isOk()).andExpect(jsonPath("$[0].password").doesNotExist());
            mockMvc.perform(get("/api/usuarios/10")).andExpect(status().isOk());
            mockMvc.perform(get("/api/usuarios/11")).andExpect(status().isNotFound());
            mockMvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"vet@petsalud.cl\",\"password\":\"ClaveVet2024\",\"rol\":\"VETERINARIO\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("VETERINARIO"));
            mockMvc.perform(put("/api/usuarios/10").contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"X\"}"))
                    .andExpect(status().isOk());
            mockMvc.perform(delete("/api/usuarios/10")).andExpect(status().isNoContent());
        }
    }

    @Nested
    @DisplayName("/api/productos")
    class Productos {
        @Test
        @WithMockUser(authorities = "CLIENTE")
        @DisplayName("CLIENTE ve el catálogo -> 200 pero no lo modifica ni ve alertas de stock -> 403")
        void cliente() throws Exception {
            when(productoService.listarProductos()).thenReturn(List.of(DatosPrueba.producto(1L, "Pipeta", "9990", 3)));
            when(productoService.listarProductosPorCategoria("Alimentos")).thenReturn(List.of());
            when(productoService.obtenerProductoPorId(1L)).thenReturn(Optional.of(DatosPrueba.producto(1L, "Pipeta", "9990", 3)));
            when(productoService.obtenerProductoPorId(2L)).thenReturn(Optional.empty());

            mockMvc.perform(get("/api/productos")).andExpect(status().isOk());
            mockMvc.perform(get("/api/productos/categoria").param("categoria", "Alimentos")).andExpect(status().isOk());
            mockMvc.perform(get("/api/productos/1")).andExpect(status().isOk());
            mockMvc.perform(get("/api/productos/2")).andExpect(status().isNotFound());
            mockMvc.perform(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
            mockMvc.perform(put("/api/productos/1").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
            mockMvc.perform(delete("/api/productos/1")).andExpect(status().isForbidden());
            mockMvc.perform(get("/api/productos/stock-bajo").param("cantidad", "5")).andExpect(status().isForbidden());
        }

        @Test
        @WithMockUser(authorities = "ADMIN")
        @DisplayName("ADMIN gestiona inventario y recibe alertas de stock bajo -> 2xx")
        void admin() throws Exception {
            Producto p = DatosPrueba.producto(1L, "Pipeta", "9990", 3);
            when(productoService.agregarProducto(any(Producto.class))).thenReturn(p);
            when(productoService.actualizarProducto(eq(1L), any(Producto.class))).thenReturn(p);
            when(productoService.listarProductosConStockBajo(5)).thenReturn(List.of(p));

            mockMvc.perform(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Pipeta\"}"))
                    .andExpect(status().isOk());
            mockMvc.perform(put("/api/productos/1").contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Pipeta\"}"))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/productos/stock-bajo").param("cantidad", "5"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].stock").value(3));
            mockMvc.perform(delete("/api/productos/1")).andExpect(status().isNoContent());
            mockMvc.perform(get("/api/productos/stock-bajo")).andExpect(status().isBadRequest()); // falta parámetro
        }
    }

    @Nested
    @DisplayName("/api/notificaciones y /api/recompensas")
    class NotificacionesYRecompensas {
        @Test
        @WithMockUser(username = DatosPrueba.EMAIL_CLIENTE, authorities = "CLIENTE")
        @DisplayName("CLIENTE ve sus notificaciones y puntos -> 200; los de otro -> 403; no emite -> 403")
        void cliente() throws Exception {
            when(notificacionService.listarNotificacionesPorUsuario(1L)).thenReturn(List.of());
            when(notificacionService.listarNotificacionesNoLeidas(1L)).thenReturn(List.of());
            when(notificacionService.obtenerNotificacionPorId(1L)).thenReturn(Optional.of(new Notificacion()));
            when(recompensaService.listarRecompensasPorUsuario(1L)).thenReturn(List.of());
            when(recompensaService.obtenerRecompensaPorId(1L)).thenReturn(Optional.empty());

            mockMvc.perform(get("/api/notificaciones/usuario/1")).andExpect(status().isOk());
            mockMvc.perform(get("/api/notificaciones/usuario/1/no-leidas")).andExpect(status().isOk());
            mockMvc.perform(get("/api/notificaciones/1")).andExpect(status().isOk());
            mockMvc.perform(put("/api/notificaciones/1/leida")).andExpect(status().isNoContent());
            mockMvc.perform(get("/api/recompensas/usuario/1")).andExpect(status().isOk());
            mockMvc.perform(get("/api/recompensas/1")).andExpect(status().isNotFound());

            mockMvc.perform(get("/api/notificaciones/usuario/2")).andExpect(status().isForbidden());
            mockMvc.perform(get("/api/recompensas/usuario/2")).andExpect(status().isForbidden());
            mockMvc.perform(post("/api/notificaciones/usuario/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/recompensas/usuario/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete("/api/recompensas/1")).andExpect(status().isForbidden());
        }

        @Test
        @WithMockUser(authorities = "ADMIN")
        @DisplayName("ADMIN envía notificaciones, asigna y elimina recompensas -> 2xx")
        void admin() throws Exception {
            when(notificacionService.enviarNotificacion(eq(1L), any(Notificacion.class))).thenReturn(new Notificacion());
            when(recompensaService.agregarRecompensa(eq(1L), any(Recompensa.class))).thenReturn(new Recompensa());

            mockMvc.perform(post("/api/notificaciones/usuario/1").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"mensaje\":\"Promo vacunas\",\"tipo\":\"Promoción\"}")).andExpect(status().isOk());
            mockMvc.perform(post("/api/recompensas/usuario/1").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"puntos\":100}")).andExpect(status().isOk());
            mockMvc.perform(delete("/api/notificaciones/1")).andExpect(status().isNoContent());
            mockMvc.perform(delete("/api/recompensas/1")).andExpect(status().isNoContent());
        }
    }
}
