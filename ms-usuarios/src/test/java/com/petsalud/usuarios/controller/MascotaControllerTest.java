package com.petsalud.usuarios.controller;

import com.petsalud.common.pruebas.ComoUsuario;
import com.petsalud.usuarios.Datos;
import com.petsalud.usuarios.entity.Mascota;
import com.petsalud.usuarios.service.MascotaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MascotaController.class)
@DisplayName("/api/mascotas: roles, dueño de los datos y enlaces hacia ms-clinica")
class MascotaControllerTest extends UsuariosWebTestBase {

    @MockBean private MascotaService mascotaService;
    private final String cuerpo = "{\"nombre\":\"Luna\",\"especie\":\"Gato\"}";

    @Test
    @ComoUsuario(id = 5, rol = "CLIENTE")
    @DisplayName("CLIENTE ve su mascota con enlaces a sus citas e historial clínico (en otro microservicio, vía gateway)")
    void clientePropia() throws Exception {
        when(mascotaService.obtener(1L)).thenReturn(Datos.firulais());
        mockMvc.perform(get("/api/mascotas/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.edad").value(3))
                .andExpect(jsonPath("$._links.citas.href").value("http://localhost/api/citas/mascota/1"))
                .andExpect(jsonPath("$._links.historial-clinico.href").value("http://localhost/api/expedientes/mascota/1"))
                .andExpect(jsonPath("$._links.agendar-cita").exists())
                .andExpect(jsonPath("$._links.mascotas").doesNotExist())
                .andExpect(jsonPath("$.propietario.password").doesNotExist());
    }

    @Test
    @ComoUsuario(id = 6, rol = "CLIENTE")
    @DisplayName("CLIENTE intenta ver o registrar mascotas de otro cliente -> 403")
    void clienteAjeno() throws Exception {
        when(mascotaService.obtener(1L)).thenThrow(new AccessDeniedException("Un cliente solo puede acceder a sus propios datos"));
        mockMvc.perform(get("/api/mascotas/1")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/mascotas/propietario/5").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/mascotas")).andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/mascotas/1")).andExpect(status().isForbidden());
    }

    @Test
    @ComoUsuario(id = 5, rol = "CLIENTE")
    @DisplayName("CLIENTE registra (201), actualiza y lista sus mascotas")
    void clienteRegistra() throws Exception {
        when(mascotaService.registrar(eq(5L), any(Mascota.class))).thenReturn(Datos.firulais());
        when(mascotaService.actualizar(eq(1L), any(Mascota.class))).thenReturn(Datos.firulais());
        when(mascotaService.listarPorPropietario(5L)).thenReturn(List.of(Datos.firulais()));
        mockMvc.perform(post("/api/mascotas/propietario/5").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated()).andExpect(header().string("Location", "http://localhost/api/mascotas/1"));
        mockMvc.perform(put("/api/mascotas/1").contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andExpect(status().isOk());
        mockMvc.perform(get("/api/mascotas/propietario/5")).andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.mascotas[0]._links.self.href").value("http://localhost/api/mascotas/1"));
    }

    @Test
    @ComoUsuario(id = 3, rol = "RECEPCIONISTA")
    @DisplayName("RECEPCIONISTA registra mascotas a nombre de clientes y ve todas; no elimina")
    void recepcion() throws Exception {
        when(mascotaService.registrar(eq(5L), any(Mascota.class))).thenReturn(Datos.firulais());
        when(mascotaService.listarTodas()).thenReturn(List.of(Datos.firulais()));
        mockMvc.perform(post("/api/mascotas/propietario/5").contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andExpect(status().isCreated());
        mockMvc.perform(get("/api/mascotas")).andExpect(status().isOk()).andExpect(jsonPath("$._embedded.mascotas[0]._links.mascotas").exists());
        mockMvc.perform(delete("/api/mascotas/1")).andExpect(status().isForbidden());
    }

    @Test
    @ComoUsuario(id = 2, rol = "VETERINARIO")
    @DisplayName("VETERINARIO consulta mascotas pero no las registra ni agenda citas")
    void veterinario() throws Exception {
        Mascota sinDueno = Mascota.builder().id(7L).nombre("Sin dueño").especie("Gato").build();
        when(mascotaService.obtener(7L)).thenReturn(sinDueno);
        mockMvc.perform(get("/api/mascotas/7")).andExpect(status().isOk())
                .andExpect(jsonPath("$._links.agendar-cita").doesNotExist())
                .andExpect(jsonPath("$._links.mascotas-propietario").doesNotExist());
        mockMvc.perform(post("/api/mascotas/propietario/5").contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andExpect(status().isForbidden());
    }

    @Test
    @ComoUsuario(id = 1, rol = "ADMIN")
    @DisplayName("ADMIN elimina (204); id no numérico -> 400; sin token -> 401")
    void admin() throws Exception {
        mockMvc.perform(delete("/api/mascotas/1")).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/mascotas/abc")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Sin token -> 401")
    void anonimo() throws Exception {
        mockMvc.perform(get("/api/mascotas/1")).andExpect(status().isUnauthorized());
    }
}
