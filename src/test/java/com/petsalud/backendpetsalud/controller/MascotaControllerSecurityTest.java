package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.service.MascotaService;
import org.junit.jupiter.api.DisplayName;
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

@WebMvcTest(MascotaController.class)
@DisplayName("Seguridad /api/mascotas")
class MascotaControllerSecurityTest extends SeguridadWebTestBase {

    @MockBean private MascotaService mascotaService;

    private final String cuerpo = "{\"nombre\":\"Luna\",\"especie\":\"Gato\"}";

    @Test
    @DisplayName("Sin autenticación -> 401")
    void anonimo() throws Exception {
        mockMvc.perform(get("/api/mascotas/propietario/1")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = DatosPrueba.EMAIL_CLIENTE, authorities = "CLIENTE")
    @DisplayName("CLIENTE registra una mascota a su nombre -> 201")
    void clienteRegistraPropia() throws Exception {
        when(mascotaService.registrarMascota(any(Mascota.class), eq(1L)))
                .thenReturn(DatosPrueba.mascota(5L, DatosPrueba.cliente()));

        mockMvc.perform(post("/api/mascotas/propietario/1").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.propietario.email").value(DatosPrueba.EMAIL_CLIENTE))
                .andExpect(jsonPath("$.propietario.password").doesNotExist());
    }

    @Test
    @WithMockUser(username = DatosPrueba.EMAIL_CLIENTE, authorities = "CLIENTE")
    @DisplayName("CLIENTE intenta registrar/listar mascotas de OTRO propietario -> 403")
    void clienteAjeno() throws Exception {
        mockMvc.perform(post("/api/mascotas/propietario/2").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/mascotas/propietario/2")).andExpect(status().isForbidden());
        verifyNoInteractions(mascotaService);
    }

    @Test
    @WithMockUser(username = DatosPrueba.EMAIL_CLIENTE, authorities = "CLIENTE")
    @DisplayName("CLIENTE lista sus mascotas, ve y actualiza una -> 200")
    void clienteListaPropias() throws Exception {
        Mascota m = DatosPrueba.mascota(5L, DatosPrueba.cliente());
        when(mascotaService.listarMascotasPorPropietario(1L)).thenReturn(List.of(m));
        when(mascotaService.obtenerMascotaPorId(5L)).thenReturn(Optional.of(m));
        when(mascotaService.actualizarMascota(eq(5L), any(Mascota.class))).thenReturn(m);

        mockMvc.perform(get("/api/mascotas/propietario/1")).andExpect(status().isOk()).andExpect(jsonPath("$._embedded.mascotas[0].nombre").value("Firulais"));
        mockMvc.perform(get("/api/mascotas/5")).andExpect(status().isOk());
        mockMvc.perform(put("/api/mascotas/5").contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    @DisplayName("VETERINARIO consulta mascotas de cualquier propietario -> 200; no registra -> 403")
    void veterinario() throws Exception {
        when(mascotaService.listarMascotasPorPropietario(2L)).thenReturn(List.of());
        when(mascotaService.obtenerMascotaPorId(9L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/mascotas/propietario/2")).andExpect(status().isOk());
        mockMvc.perform(get("/api/mascotas/9")).andExpect(status().isNotFound());
        mockMvc.perform(post("/api/mascotas/propietario/2").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    @DisplayName("CLIENTE no elimina mascotas -> 403")
    void clienteNoElimina() throws Exception {
        mockMvc.perform(delete("/api/mascotas/5")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    @DisplayName("ADMIN elimina -> 204; mascota inexistente -> 404")
    void adminElimina() throws Exception {
        doThrow(new RecursoNoEncontradoException("Mascota no encontrada")).when(mascotaService).eliminarMascota(9L);

        mockMvc.perform(delete("/api/mascotas/5")).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/mascotas/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Mascota no encontrada"));
    }
}
