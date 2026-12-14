package com.gestion.turnos.dtos.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterComercioRequest(
    @NotBlank(message = "El nombre comercial es obligatorio") @Size(max = 120) String nombreComercial,

    @NotBlank(message = "El teléfono de notificaciones es obligatorio") @Size(max = 30) String telefonoNotificaciones,

    @NotBlank(message = "El email es obligatorio") @Email(message = "Formato de email inválido") @Size(max = 150) String email,

    @NotBlank(message = "La contraseña es obligatoria") @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres") String password) {
}