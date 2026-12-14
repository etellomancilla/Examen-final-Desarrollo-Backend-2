package com.petsalud.usuarios.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petsalud.common.seguridad.JwtService;
import com.petsalud.common.seguridad.RespuestasSeguridadJson;
import com.petsalud.usuarios.hateoas.MascotaModelAssembler;
import com.petsalud.usuarios.hateoas.UsuarioModelAssembler;
import com.petsalud.usuarios.repository.UsuarioRepository;
import com.petsalud.usuarios.security.SecurityConfig;
import com.petsalud.usuarios.security.UsuarioDetailsService;
import com.petsalud.usuarios.security.VerificadorUsuarioBd;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** Base @WebMvcTest con la seguridad REAL de ms-usuarios y la capa de datos simulada. */
@Import({SecurityConfig.class, UsuarioDetailsService.class, VerificadorUsuarioBd.class, JwtService.class,
        RespuestasSeguridadJson.class, UsuarioModelAssembler.class, MascotaModelAssembler.class})
abstract class UsuariosWebTestBase {
    @Autowired protected MockMvc mockMvc;
    @Autowired protected ObjectMapper objectMapper;
    @Autowired protected JwtService jwtService;
    @MockBean protected UsuarioRepository usuarioRepository;
}
