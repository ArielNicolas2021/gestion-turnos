package com.gestion.turnos.controllers;

import com.gestion.turnos.dtos.agenda.AgendaDiariaResumenResponse;
import com.gestion.turnos.dtos.agenda.DetalleTurnoAdminResponse;
import com.gestion.turnos.dtos.agenda.TurnoAgendaResponse;
import com.gestion.turnos.models.enums.EstadoTurno;
import com.gestion.turnos.services.AgendaAdminService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * Endpoints administrativos para la gestión operativa de la agenda diaria
 * (RF-12, RN-07).
 */
@RestController
@RequestMapping("/api/admin/agenda")
public class AdminAgendaController {

  private final AgendaAdminService agendaAdminService;

  public AdminAgendaController(AgendaAdminService agendaAdminService) {
    this.agendaAdminService = agendaAdminService;
  }

  /**
   * Lista los turnos del día (por defecto fecha actual) con resumen de KPIs
   * y filtro opcional por profesionalId.
   * Ej: GET /api/admin/agenda?fecha=2026-12-16&profesionalId=1
   */
  @GetMapping
  public ResponseEntity<AgendaDiariaResumenResponse> listarAgenda(
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
      @RequestParam(required = false) Long profesionalId) {
    LocalDate fechaConsulta = (fecha != null) ? fecha : LocalDate.now();
    return ResponseEntity.ok(agendaAdminService.obtenerAgendaDiaria(fechaConsulta, profesionalId));
  }

  /**
   * Obtiene el detalle completo de un turno puntual (auditoría de seña, cliente,
   * servicio y profesional).
   * Ej: GET /api/admin/agenda/turnos/15
   */
  @GetMapping("/turnos/{id}")
  public ResponseEntity<DetalleTurnoAdminResponse> obtenerDetalleTurno(@PathVariable Long id) {
    return ResponseEntity.ok(agendaAdminService.obtenerDetalleTurno(id));
  }

  /**
   * Marca el turno como COMPLETADO e incrementa el contador de asistencias del
   * cliente.
   */
  @PatchMapping("/turnos/{id}/completar")
  public ResponseEntity<TurnoAgendaResponse> marcarCompletado(@PathVariable Long id) {
    return ResponseEntity.ok(agendaAdminService.marcarAsistencia(id, EstadoTurno.COMPLETADO));
  }

  /**
   * Marca el turno como AUSENTE (No-Show), incrementa ausencias del cliente
   * y consolida la seña como RETENIDO a favor del comercio (RN-07).
   */
  @PatchMapping("/turnos/{id}/ausente")
  public ResponseEntity<TurnoAgendaResponse> marcarAusente(@PathVariable Long id) {
    return ResponseEntity.ok(agendaAdminService.marcarAsistencia(id, EstadoTurno.AUSENTE));
  }
}