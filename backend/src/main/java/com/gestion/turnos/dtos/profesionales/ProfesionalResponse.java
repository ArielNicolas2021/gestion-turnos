package com.gestion.turnos.dtos.profesionales;

import com.gestion.turnos.models.Profesional;

/**
 * DTO de salida con la información del profesional.
 */
public record ProfesionalResponse(
    Long id,
    String nombre,
    String especialidad,
    Boolean activo) {
  public static ProfesionalResponse fromEntity(Profesional profesional) {
    return new ProfesionalResponse(
        profesional.getId(),
        profesional.getNombre(),
        profesional.getEspecialidad(),
        profesional.getActivo());
  }
}