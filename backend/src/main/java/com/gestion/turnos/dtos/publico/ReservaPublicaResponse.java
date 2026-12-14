package com.gestion.turnos.dtos.publico;

import com.gestion.turnos.models.Turno;
import com.gestion.turnos.models.enums.EstadoTurno;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * DTO de salida tras crear la reserva.
 * Devuelve el profesional finalmente asignado, el estado inicial
 * (PENDIENTE_PAGO o CONFIRMADO
 * si la seña es $0 según RN-01), el vencimiento del bloqueo temporal de 15 min
 * (RN-02)
 * y el token único para autogestión (RF-08).
 */
public record ReservaPublicaResponse(
    Long turnoId,
    String comercioNombre,
    String servicioNombre,
    Long profesionalId,
    String profesionalNombre,
    LocalDate fecha,
    LocalTime horaInicio,
    LocalTime horaFin,
    EstadoTurno estado,
    BigDecimal montoSena,
    LocalDateTime expiraEn,
    String tokenGestion) {
  public static ReservaPublicaResponse fromEntity(Turno turno) {
    return new ReservaPublicaResponse(
        turno.getId(),
        turno.getComercio().getNombreComercial(),
        turno.getServicio().getNombre(),
        turno.getProfesional().getId(),
        turno.getProfesional().getNombre(),
        turno.getFecha(),
        turno.getHoraInicio(),
        turno.getHoraFin(),
        turno.getEstado(),
        turno.getServicio().getMontoSena(),
        turno.getExpiraEn(),
        turno.getTokenGestion());
  }
}