package com.gestion.turnos.dtos.profesionales;

import com.gestion.turnos.models.DisponibilidadHoraria;
import java.time.LocalTime;

/**
 * DTO de salida para visualizar cada bloque configurado en la grilla semanal.
 */
public record DisponibilidadResponse(
    Long id,
    Integer diaSemana,
    LocalTime horaInicio,
    LocalTime horaFin) {
  public static DisponibilidadResponse fromEntity(DisponibilidadHoraria entity) {
    return new DisponibilidadResponse(
        entity.getId(),
        entity.getDiaSemana(),
        entity.getHoraInicio(),
        entity.getHoraFin());
  }
}