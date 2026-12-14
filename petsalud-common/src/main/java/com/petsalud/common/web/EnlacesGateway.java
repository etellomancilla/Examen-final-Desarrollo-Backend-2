package com.petsalud.common.web;

import org.springframework.hateoas.Link;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Construye enlaces HATEOAS hacia recursos de OTRO microservicio.
 * Usa el host de la petición actual (que, detrás del API Gateway, es el del gateway gracias a las
 * cabeceras X-Forwarded-*), por lo que el enlace funciona para el cliente aunque el recurso viva en otro servicio.
 */
public final class EnlacesGateway {

    private EnlacesGateway() {
    }

    public static Link enlace(String ruta, String rel) {
        String base = ServletUriComponentsBuilder.fromCurrentContextPath().replacePath(null).replaceQuery(null).toUriString();
        return Link.of(base + ruta, rel);
    }
}
