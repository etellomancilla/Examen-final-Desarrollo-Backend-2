package com.petsalud.backendpetsalud.dto;

/** Respuesta del login: token JWT y datos básicos de la sesión. */
public record LoginResponse(String token, String tipo, long expiraEnSegundos, String email, String rol) {
}
