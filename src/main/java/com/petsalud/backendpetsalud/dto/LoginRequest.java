package com.petsalud.backendpetsalud.dto;

/** Credenciales enviadas a POST /api/auth/login. */
public record LoginRequest(String email, String password) {
}
