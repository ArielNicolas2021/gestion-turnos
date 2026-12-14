package com.gestion.turnos.dtos.publico;

import com.gestion.turnos.models.enums.EstadoPago;
import com.gestion.turnos.models.enums.EstadoTurno;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Respuesta devuelta al cliente tras confirmar la cancelación de su turno
 * (RF-09).
 * Comunica de manera transparente la liberación del horario y el destino
 * financiero de la seña (RN-04 / RN-05).
 */
public record CancelacionTurnoResponse(
    Long turnoId,
    String tokenGestion,
    LocalDate fecha,
    LocalTime horaInicio,
    EstadoTurno estadoTurno,
    boolean horarioLiberado,
    BigDecimal montoSena,
    EstadoPago estadoSena,
    boolean senaConservadaAFavor,
    String mensajeResultado) {
}