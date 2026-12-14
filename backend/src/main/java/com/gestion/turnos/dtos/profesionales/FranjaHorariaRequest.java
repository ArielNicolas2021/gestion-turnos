package com.gestion.turnos.dtos.profesionales;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;

/**
 * Representa una franja horaria individual dentro de un día de la semana
 * (0=Domingo .. 6=Sábado).
 * Permite cargar turnos partidos en un mismo día (ej. 09:00-13:00 y
 * 16:00-20:00).
 */
public record FranjaHorariaRequest(
    @NotNull(message = "El día de la semana es obligatorio") @Min(value = 0, message = "El día debe estar entre 0 (Domingo) y 6 (Sábado)") @Max(value = 6, message = "El día debe estar entre 0 (Domingo) y 6 (Sábado)") Integer diaSemana,

    @NotNull(message = "La hora de inicio es obligatoria") LocalTime horaInicio,

    @NotNull(message = "La hora de fin es obligatoria") LocalTime horaFin) {
}