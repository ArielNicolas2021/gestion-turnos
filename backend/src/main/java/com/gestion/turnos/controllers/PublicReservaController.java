package com.gestion.turnos.controllers;

import com.gestion.turnos.dtos.publico.CrearReservaRequest;
import com.gestion.turnos.dtos.publico.ReservaPublicaResponse;
import com.gestion.turnos.services.ReservaPublicaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoint público para que el cliente final confirme su reserva (RF-06).
 * Permitido sin autenticación en SecurityConfig bajo /api/public/**.
 */
@RestController
@RequestMapping("/api/public")
public class PublicReservaController {

  private final ReservaPublicaService reservaService;

  public PublicReservaController(ReservaPublicaService reservaService) {
    this.reservaService = reservaService;
  }

  /**
   * Crea una reserva bloqueando el horario temporalmente por 15 minutos (si
   * requiere seña)
   * o confirmándola al instante (si la seña es $0).
   */
  @PostMapping("/{slug}/reservas")
  public ResponseEntity<ReservaPublicaResponse> crearReserva(
      @PathVariable String slug,
      @Valid @RequestBody CrearReservaRequest request) {
    ReservaPublicaResponse response = reservaService.crearReserva(slug, request);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }
}