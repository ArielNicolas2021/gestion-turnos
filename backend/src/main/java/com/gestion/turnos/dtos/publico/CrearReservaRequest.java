package com.gestion.turnos.dtos.publico;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * DTO de entrada para confirmar una reserva pública desde el link del comercio
 * (RF-06).
 * El campo profesionalId es opcional: si llega null, el motor asigna
 * automáticamente
 * un profesional libre priorizando el que tenga menor carga horaria en esa
 * fecha.
 */
public record CrearReservaRequest(
    @NotNull(message = "El servicio es obligatorio") Long servicioId,

    // Opcional: null indica modo "Me da igual"
    Long profesionalId,

    @NotNull(message = "La fecha del turno es obligatoria") @FutureOrPresent(message = "La fecha del turno no puede ser anterior a hoy") LocalDate fecha,

    @NotNull(message = "La hora de inicio es obligatoria") LocalTime horaInicio,

    @NotBlank(message = "El nombre completo del cliente es obligatorio") @Size(max = 120, message = "El nombre no puede superar los 120 caracteres") String nombreCliente,

    @NotBlank(message = "El teléfono de WhatsApp es obligatorio") @Size(max = 30, message = "El teléfono no puede superar los 30 caracteres") String telefonoWhatsapp,

    @Email(message = "Formato de email inválido") @Size(max = 150) String emailCliente) {
}