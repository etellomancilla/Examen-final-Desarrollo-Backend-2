package com.petsalud.common.seguridad;

/**
 * Roles del sistema. Reflejan la estructura organizativa de cada sucursal de PetSalud.
 * SERVICIO se usa solo para la comunicación interna entre microservicios.
 */
public final class Roles {

    public static final String CLIENTE = "CLIENTE";
    public static final String VETERINARIO = "VETERINARIO";
    public static final String RECEPCIONISTA = "RECEPCIONISTA";
    public static final String ENCARGADO_INVENTARIO = "ENCARGADO_INVENTARIO";
    public static final String ADMIN = "ADMIN";
    public static final String SERVICIO = "SERVICIO";

    private Roles() {
    }
}
