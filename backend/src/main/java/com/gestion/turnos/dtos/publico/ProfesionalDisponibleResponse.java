package com.gestion.turnos.dtos.publico;

import com.gestion.turnos.models.Profesional;

/**
 * Representa un profesional activo que tiene franja horaria laboral configurada
 * en la fecha consultada por el cliente.
 */
public record ProfesionalDisponibleResponse(
    Long id,
    String nombre,
    String especialidad) {
  public static ProfesionalDisponibleResponse fromEntity(Profesional profesional) {
    return new ProfesionalDisponibleResponse(
        profesional.getId(),
        profesional.getNombre(),
        profesional.getEspecialidad());
  }
}