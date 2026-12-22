package com.gestion.turnos.dtos.publico;

import com.gestion.turnos.models.Turno;
import com.gestion.turnos.models.enums.EstadoTurno;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * DTO de salida tras crear una reserva pública (RF-06 / RF-07).
 * Si el servicio requiere seña (montoSena > 0), incluye la URL initPoint de
 * Mercado Pago
 * para que el frontend redirija al cliente al checkout de pago.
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
    String tokenGestion,
    String initPoint) {
  public static ReservaPublicaResponse fromEntity(Turno turno, String initPoint) {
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
        turno.getTokenGestion(),
        initPoint);
  }
}