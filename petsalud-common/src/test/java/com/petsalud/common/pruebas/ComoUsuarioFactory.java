package com.petsalud.common.pruebas;

import com.petsalud.common.seguridad.UsuarioAutenticado;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

import java.util.List;

public class ComoUsuarioFactory implements WithSecurityContextFactory<ComoUsuario> {

    @Override
    public SecurityContext createSecurityContext(ComoUsuario anotacion) {
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(autenticacion(anotacion.id(), anotacion.email(), anotacion.rol()));
        return contexto;
    }

    public static UsernamePasswordAuthenticationToken autenticacion(long id, String email, String rol) {
        return new UsernamePasswordAuthenticationToken(new UsuarioAutenticado(id, email, rol), null,
                List.of(new SimpleGrantedAuthority(rol)));
    }

    /** Para pruebas unitarias sin Spring: deja al usuario indicado en el contexto de seguridad. */
    public static void iniciarSesion(long id, String rol) {
        SecurityContextHolder.getContext().setAuthentication(autenticacion(id, "usuario@petsalud.cl", rol));
    }
}
