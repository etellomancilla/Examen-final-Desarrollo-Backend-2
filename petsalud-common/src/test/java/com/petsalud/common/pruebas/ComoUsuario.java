package com.petsalud.common.pruebas;

import org.springframework.security.test.context.support.WithSecurityContext;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Ejecuta la prueba como un usuario autenticado con id, email y rol, igual que si viniera de un JWT válido.
 * A diferencia de @WithMockUser, el principal es un UsuarioAutenticado con su id, necesario para el control por dueño.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
@WithSecurityContext(factory = ComoUsuarioFactory.class)
public @interface ComoUsuario {
    long id() default 1L;

    String rol();

    String email() default "usuario@petsalud.cl";
}
