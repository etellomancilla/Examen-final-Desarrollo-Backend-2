package com.petsalud.backendpetsalud.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petsalud.backendpetsalud.DatosPrueba;
import com.petsalud.backendpetsalud.hateoas.*;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.security.ControlAccesoPropietario;
import com.petsalud.backendpetsalud.security.JwtService;
import com.petsalud.backendpetsalud.security.RespuestasSeguridadJson;
import com.petsalud.backendpetsalud.security.SecurityConfig;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.lenient;

/**
 * Base para pruebas de seguridad de la capa web (@WebMvcTest).
 * Carga la configuración de seguridad REAL (SecurityConfig, filtro JWT, UsuarioDetailsService)
 * y simula solo la capa de datos, para validar 401 / 403 / 2xx por rol.
 */
@Import({SecurityConfig.class, UsuarioDetailsService.class, ControlAccesoPropietario.class,
        JwtService.class, RespuestasSeguridadJson.class,
        // Ensambladores HATEOAS: construyen los enlaces de cada respuesta
        CitaModelAssembler.class, ExpedienteMedicoModelAssembler.class, MascotaModelAssembler.class,
        ProductoModelAssembler.class, VentaModelAssembler.class, RecompensaModelAssembler.class,
        NotificacionModelAssembler.class, UsuarioModelAssembler.class})
abstract class SeguridadWebTestBase {

    @Autowired protected MockMvc mockMvc;
    @Autowired protected ObjectMapper objectMapper;
    @MockBean protected UsuarioRepository usuarioRepository;

    @BeforeEach
    void registrarUsuariosConocidos() {
        lenient().when(usuarioRepository.findByEmail(DatosPrueba.EMAIL_CLIENTE)).thenReturn(Optional.of(DatosPrueba.cliente()));
        lenient().when(usuarioRepository.findByEmail(DatosPrueba.EMAIL_OTRO_CLIENTE)).thenReturn(Optional.of(DatosPrueba.otroCliente()));
    }
}
