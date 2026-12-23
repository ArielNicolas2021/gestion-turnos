package com.gestion.turnos.dtos.admin;

import jakarta.validation.constraints.NotBlank;

public record ActualizarConfiguracionNotificacionesRequest(
    @NotBlank(message = "El número de WhatsApp para alertas es obligatorio.") String telefonoNotificaciones) {
}