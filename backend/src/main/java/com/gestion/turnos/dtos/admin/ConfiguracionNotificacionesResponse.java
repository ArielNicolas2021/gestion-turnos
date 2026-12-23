package com.gestion.turnos.dtos.admin;

public record ConfiguracionNotificacionesResponse(
    Long comercioId,
    String nombreComercial,
    String telefonoNotificaciones) {
}