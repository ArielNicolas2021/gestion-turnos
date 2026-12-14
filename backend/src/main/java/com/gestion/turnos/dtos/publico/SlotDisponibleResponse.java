package com.gestion.turnos.dtos.publico;

import java.time.LocalTime;
import java.util.List;

/**
 * Representa un horario de inicio disponible (slot) donde cabe la duración
 * completa
 * del servicio elegido. Incluye los IDs de los profesionales disponibles en ese
 * horario
 * para que el frontend pueda asignarlo al confirmar la reserva (especialmente
 * en modo "Me da igual").
 */
public record SlotDisponibleResponse(
    LocalTime horaInicio,
    LocalTime horaFin,
    List<Long> profesionalesIds) {
}