package com.gestion.turnos.controllers;

import com.gestion.turnos.dtos.publico.DisponibilidadPublicaResponse;
import com.gestion.turnos.services.DisponibilidadPublicaService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * Endpoints públicos de consulta para clientes finales (sin autenticación
 * requerida).
 * Permite calcular disponibilidad en tiempo real antes de iniciar la reserva
 * (RF-05).
 */
@RestController
@RequestMapping("/api/public")
public class PublicDisponibilidadController {

  private final DisponibilidadPublicaService disponibilidadService;

  public PublicDisponibilidadController(DisponibilidadPublicaService disponibilidadService) {
    this.disponibilidadService = disponibilidadService;
  }

  /**
   * Consulta los profesionales que trabajan en la fecha dada y los horarios
   * libres reales.
   *
   * Ejemplo modo "Me da igual":
   * GET /api/public/barberia-central/disponibilidad?servicioId=1&fecha=2026-12-20
   *
   * Ejemplo profesional puntual:
   * GET
   * /api/public/barberia-central/disponibilidad?servicioId=1&fecha=2026-12-20&profesionalId=3
   */
  @GetMapping("/{slug}/disponibilidad")
  public ResponseEntity<DisponibilidadPublicaResponse> obtenerDisponibilidad(
      @PathVariable String slug,
      @RequestParam Long servicioId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
      @RequestParam(required = false) Long profesionalId) {
    return ResponseEntity.ok(
        disponibilidadService.consultarDisponibilidad(slug, servicioId, fecha, profesionalId));
  }
}