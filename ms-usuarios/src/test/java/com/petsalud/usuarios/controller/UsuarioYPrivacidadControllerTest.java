package com.petsalud.usuarios.controller;

import com.petsalud.common.pruebas.ComoUsuario;
import com.petsalud.usuarios.Datos;
import com.petsalud.usuarios.dto.ActualizarPerfilRequest;
import com.petsalud.usuarios.dto.MisDatosResponse;
import com.petsalud.usuarios.dto.RegistroRequest;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.service.MascotaService;
import com.petsalud.usuarios.service.PrivacidadService;
import com.petsalud.usuarios.service.UsuarioService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {UsuarioController.class, PrivacidadController.class, ApiRootController.class, InternoController.class})
@DisplayName("Usuarios, privacidad, punto de entrada e internos")
class UsuarioYPrivacidadControllerTest extends UsuariosWebTestBase {

    @MockBean private UsuarioService usuarioService;
    @MockBean private PrivacidadService privacidadService;
    @MockBean private MascotaService mascotaService;

    @Nested
    @DisplayName("/api/usuarios")
    class Usuarios {
        @Test
        @DisplayName("Registro público -> 201 con Location, sin contraseña y con enlaces a compras, puntos y notificaciones")
        void registro() throws Exception {
            when(usuarioService.registrarCliente(any(RegistroRequest.class))).thenReturn(Datos.ana());
            mockMvc.perform(post("/api/usuarios/registro").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"ana@mail.cl\",\"password\":\"Cliente2026!\",\"aceptaPoliticaPrivacidad\":true}"))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", "http://localhost/api/usuarios/5"))
                    .andExpect(jsonPath("$.password").doesNotExist())
                    .andExpect(jsonPath("$._links.mascotas.href").value("http://localhost/api/mascotas/propietario/5"))
                    .andExpect(jsonPath("$._links.compras.href").value("http://localhost/api/ventas/cliente/5"))
                    .andExpect(jsonPath("$._links.saldo-puntos.href").value("http://localhost/api/recompensas/usuario/5/saldo"))
                    .andExpect(jsonPath("$._links.usuarios").doesNotExist());
        }

        @Test
        @DisplayName("Registro sin consentimiento -> 400")
        void registroSinConsentimiento() throws Exception {
            when(usuarioService.registrarCliente(any())).thenThrow(new IllegalArgumentException("Debe aceptar la política de tratamiento de datos personales para registrarse"));
            mockMvc.perform(post("/api/usuarios/registro").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"a@b.cl\"}"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.containsString("política")));
        }

        @Test
        @ComoUsuario(id = 3, rol = "RECEPCIONISTA")
        @DisplayName("RECEPCIONISTA busca clientes -> 200; no crea ni elimina usuarios -> 403")
        void recepcion() throws Exception {
            when(usuarioService.listar(Rol.CLIENTE)).thenReturn(List.of(Datos.ana()));
            mockMvc.perform(get("/api/usuarios").param("rol", "CLIENTE")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._embedded.usuarios[0].email").value("ana@mail.cl"));
            mockMvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
            mockMvc.perform(delete("/api/usuarios/5")).andExpect(status().isForbidden());
            mockMvc.perform(get("/api/usuarios/5")).andExpect(status().isForbidden());
        }

        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("CLIENTE no administra usuarios -> 403")
        void cliente() throws Exception {
            mockMvc.perform(get("/api/usuarios")).andExpect(status().isForbidden());
        }

        @Test
        @ComoUsuario(id = 1, rol = "ADMIN")
        @DisplayName("ADMIN crea personal (201), consulta, actualiza y da de baja (204)")
        void admin() throws Exception {
            Usuario vet = Datos.usuario(2L, "vet@petsalud.cl", Rol.VETERINARIO);
            when(usuarioService.crearConRol(any(Usuario.class))).thenReturn(vet);
            when(usuarioService.obtenerObligatorio(2L)).thenReturn(vet);
            when(usuarioService.actualizarPerfil(eq(2L), any(ActualizarPerfilRequest.class))).thenReturn(vet);
            when(usuarioService.listar(null)).thenReturn(List.of(vet));
            mockMvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"vet@petsalud.cl\",\"password\":\"Vet2026!x\",\"rol\":\"VETERINARIO\"}"))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.rol").value("VETERINARIO"))
                    .andExpect(jsonPath("$._links.mascotas").doesNotExist());
            mockMvc.perform(get("/api/usuarios/2")).andExpect(status().isOk()).andExpect(jsonPath("$._links.usuarios").exists());
            mockMvc.perform(get("/api/usuarios")).andExpect(status().isOk());
            mockMvc.perform(put("/api/usuarios/2").contentType(MediaType.APPLICATION_JSON).content("{\"telefono\":\"+569\"}")).andExpect(status().isOk());
            mockMvc.perform(delete("/api/usuarios/2")).andExpect(status().isNoContent());
            verify(usuarioService).anonimizar(2L);
        }
    }

    @Nested
    @DisplayName("/api/privacidad (Ley de Protección de Datos Personales)")
    class Privacidad {
        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE", email = "ana@mail.cl")
        @DisplayName("El titular descarga sus datos con enlaces a rectificar y eliminar su cuenta")
        void misDatos() throws Exception {
            when(privacidadService.exportar(5L)).thenReturn(new MisDatosResponse(Datos.ana(), List.of(Datos.firulais()),
                    LocalDateTime.of(2026, 12, 1, 10, 0), LocalDateTime.now(), "nota"));
            mockMvc.perform(get("/api/privacidad/mis-datos")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.usuario.email").value("ana@mail.cl"))
                    .andExpect(jsonPath("$.usuario.password").doesNotExist())
                    .andExpect(jsonPath("$.mascotas[0].nombre").value("Firulais"))
                    .andExpect(jsonPath("$._links.rectificar.href").value("http://localhost/api/privacidad/mis-datos"))
                    .andExpect(jsonPath("$._links.eliminar-cuenta.href").value("http://localhost/api/privacidad/mi-cuenta"));
        }

        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("Rectificar (200) y eliminar la cuenta (204) siempre sobre el usuario del token")
        void rectificarYSuprimir() throws Exception {
            when(privacidadService.rectificar(eq(5L), any())).thenReturn(Datos.ana());
            mockMvc.perform(put("/api/privacidad/mis-datos").contentType(MediaType.APPLICATION_JSON).content("{\"recibirPromociones\":false}"))
                    .andExpect(status().isOk());
            mockMvc.perform(delete("/api/privacidad/mi-cuenta")).andExpect(status().isNoContent());
            verify(privacidadService).suprimir(5L);
        }

        @Test
        @DisplayName("Sin token -> 401")
        void anonimo() throws Exception {
            mockMvc.perform(get("/api/privacidad/mis-datos")).andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("GET /api (punto de entrada HATEOAS)")
    class PuntoDeEntrada {
        @Test
        @DisplayName("Sin token: login, registro, catálogo, sucursales y Swagger")
        void anonimo() throws Exception {
            mockMvc.perform(get("/api")).andExpect(status().isOk())
                    .andExpect(jsonPath("$._links.login.href").value("http://localhost/api/auth/login"))
                    .andExpect(jsonPath("$._links.swagger-ui").exists())
                    .andExpect(jsonPath("$._links.productos.href").value("http://localhost/api/productos"))
                    .andExpect(jsonPath("$._links.sucursales").exists())
                    .andExpect(jsonPath("$._links.usuario-actual").doesNotExist())
                    .andExpect(jsonPath("$._links.citas").doesNotExist());
        }

        @Test
        @ComoUsuario(id = 5, rol = "CLIENTE")
        @DisplayName("CLIENTE: sus mascotas, citas, compras, puntos y datos personales")
        void cliente() throws Exception {
            mockMvc.perform(get("/api"))
                    .andExpect(jsonPath("$._links.mis-mascotas.href").value("http://localhost/api/mascotas/propietario/5"))
                    .andExpect(jsonPath("$._links.mis-puntos.href").value("http://localhost/api/recompensas/usuario/5/saldo"))
                    .andExpect(jsonPath("$._links.mis-datos-personales").exists())
                    .andExpect(jsonPath("$._links.expedientes").doesNotExist())
                    .andExpect(jsonPath("$._links.reportes").doesNotExist());
        }

        @Test
        @ComoUsuario(id = 4, rol = "ENCARGADO_INVENTARIO")
        @DisplayName("ENCARGADO_INVENTARIO: alertas de stock y pedidos a proveedores")
        void inventario() throws Exception {
            mockMvc.perform(get("/api")).andExpect(jsonPath("$._links.alertas-stock").exists())
                    .andExpect(jsonPath("$._links.pedidos-proveedores").exists())
                    .andExpect(jsonPath("$._links.citas").doesNotExist());
        }

        @Test
        @ComoUsuario(id = 1, rol = "ADMIN")
        @DisplayName("ADMIN: todas las colecciones de los cuatro microservicios")
        void admin() throws Exception {
            mockMvc.perform(get("/api")).andExpect(jsonPath("$._links.usuarios").exists())
                    .andExpect(jsonPath("$._links.expedientes").exists()).andExpect(jsonPath("$._links.ventas").exists())
                    .andExpect(jsonPath("$._links.reportes").exists()).andExpect(jsonPath("$._links.campanias").exists());
        }
    }

    @Nested
    @DisplayName("Internos")
    class Internos {
        @Test
        @ComoUsuario(id = 0, rol = "SERVICIO", email = "ms-fidelizacion")
        @DisplayName("Lista clientes (opcionalmente solo los que aceptan promociones) y mascotas mínimas")
        void internos() throws Exception {
            Usuario pedro = Datos.pedro();
            pedro.setRecibirPromociones(false);
            when(usuarioService.listar(Rol.CLIENTE)).thenReturn(List.of(Datos.ana(), pedro));
            when(mascotaService.obtenerSinControl(1L)).thenReturn(Datos.firulais());
            mockMvc.perform(get("/api/internal/usuarios")).andExpect(jsonPath("$.length()").value(2));
            mockMvc.perform(get("/api/internal/usuarios").param("promociones", "true"))
                    .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].email").value("ana@mail.cl"));
            mockMvc.perform(get("/api/internal/mascotas/1")).andExpect(jsonPath("$.propietarioId").value(5));
        }
    }
}
