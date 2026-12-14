package com.gestion.turnos.dtos.agenda;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Respuesta integral de la Agenda Diaria del comercio (RF-12).
 * Combina el listado cronológico de turnos con los KPIs operativos del día.
 */
public record AgendaDiariaResumenResponse(
    LocalDate fecha,
    Long profesionalIdFiltro,
    int totalTurnosActivos,
    int cantidadConfirmados,
    int cantidadPendientesPago,
    int cantidadCompletados,
    int cantidadAusentes,
    BigDecimal totalSenasCobradasORetenidas,
    List<TurnoAgendaResponse> turnos) {
}