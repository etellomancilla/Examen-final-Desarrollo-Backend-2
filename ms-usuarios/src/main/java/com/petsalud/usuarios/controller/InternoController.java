package com.petsalud.usuarios.controller;

import com.petsalud.usuarios.dto.MascotaInterna;
import com.petsalud.usuarios.dto.UsuarioInterno;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.service.MascotaService;
import com.petsalud.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Endpoints que consumen los otros microservicios (rol SERVICIO). El API Gateway no los enruta,
 * así que no son accesibles desde fuera. Exponen solo los datos mínimos necesarios.
 */
@Hidden
@RestController
@RequestMapping("/api/internal")
public class InternoController {

    private final UsuarioService usuarioService;
    private final MascotaService mascotaService;

    public InternoController(UsuarioService usuarioService, MascotaService mascotaService) {
        this.usuarioService = usuarioService;
        this.mascotaService = mascotaService;
    }

    @GetMapping("/usuarios/{id}")
    public UsuarioInterno usuario(@PathVariable Long id) {
        return UsuarioInterno.de(usuarioService.obtenerObligatorio(id));
    }

    /** Clientes activos; con promociones=true, solo los que aceptan campañas (derecho de oposición). */
    @GetMapping("/usuarios")
    public List<UsuarioInterno> clientes(@RequestParam(defaultValue = "false") boolean promociones) {
        return usuarioService.listar(Rol.CLIENTE).stream()
                .filter(u -> !promociones || u.isRecibirPromociones())
                .map(UsuarioInterno::de).toList();
    }

    @GetMapping("/mascotas/{id}")
    public MascotaInterna mascota(@PathVariable Long id) {
        return MascotaInterna.de(mascotaService.obtenerSinControl(id));
    }
}
