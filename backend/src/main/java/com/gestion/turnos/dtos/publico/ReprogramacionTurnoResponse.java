package com.gestion.turnos.dtos.publico;

import com.gestion.turnos.models.enums.EstadoPago;
import com.gestion.turnos.models.enums.EstadoTurno;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * DTO de salida tras completar la reprogramación única de un turno (RN-06).
 */
public record ReprogramacionTurnoResponse(
    Long turnoId,
    String tokenGestion,
    String servicioNombre,
    Long profesionalId,
    String profesionalNombre,
    LocalDate fechaAnterior,
    LocalTime horaInicioAnterior,
    LocalDate nuevaFecha,
    LocalTime nuevaHoraInicio,
    LocalTime nuevaHoraFin,
    EstadoTurno estadoTurno,
    boolean reprogramado,
    BigDecimal montoSena,
    EstadoPago estadoSena,
    String mensajeResultado) {
}