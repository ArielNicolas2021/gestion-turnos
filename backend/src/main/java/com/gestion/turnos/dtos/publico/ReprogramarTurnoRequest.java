package com.gestion.turnos.dtos.publico;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * DTO de entrada para reprogramar un turno confirmado mediante su token único
 * (RF-09, RN-06).
 * El campo nuevoProfesionalId es opcional: si es null, se intenta reprogramar
 * con el mismo
 * profesional que tenía asignado el turno original.
 */
public record ReprogramarTurnoRequest(
    @NotNull(message = "La nueva fecha es obligatoria") @FutureOrPresent(message = "La nueva fecha no puede ser anterior a hoy") LocalDate nuevaFecha,

    @NotNull(message = "La nueva hora de inicio es obligatoria") LocalTime nuevaHoraInicio,

    // Opcional: si es null, se mantiene el profesional asignado originalmente
    Long nuevoProfesionalId) {
}