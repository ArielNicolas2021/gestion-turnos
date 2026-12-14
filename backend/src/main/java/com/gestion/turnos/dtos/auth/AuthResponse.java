package com.gestion.turnos.dtos.auth;

public record AuthResponse(
    String token,
    Long comercioId,
    String nombreComercial,
    String slugUrl,
    String email) {
}