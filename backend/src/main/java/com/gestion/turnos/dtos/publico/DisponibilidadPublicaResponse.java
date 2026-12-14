package com.gestion.turnos.dtos.publico;

import java.time.LocalDate;
import java.util.List;

/**
 * Respuesta unificada del motor de disponibilidad pública (RF-05).
 * Siempre devuelve la lista de profesionales que trabajan ese día para poblar
 * el selector,
 * junto con los horarios libres filtrados según si se eligió un profesional
 * puntual o "Me da igual".
 */
public record DisponibilidadPublicaResponse(
    String comercioSlug,
    LocalDate fecha,
    Long servicioId,
    Integer duracionServicioMinutos,
    List<ProfesionalDisponibleResponse> profesionalesDisponibles,
    List<SlotDisponibleResponse> slotsDisponibles) {
}