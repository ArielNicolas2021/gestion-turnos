package com.gestion.turnos.controllers;

import com.gestion.turnos.dtos.publico.CancelacionTurnoResponse;
import com.gestion.turnos.dtos.publico.DetalleTurnoPublicoResponse;
import com.gestion.turnos.services.AutogestionTurnoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador público de autogestión para que el cliente final consulte
 * o cancele su reserva mediante su token único sin necesidad de contraseña
 * (RF-08, RF-09).
 */
@RestController
@RequestMapping("/api/public/turnos")
public class PublicAutogestionController {

  private final AutogestionTurnoService autogestionService;

  public PublicAutogestionController(AutogestionTurnoService autogestionService) {
    this.autogestionService = autogestionService;
  }

  /**
   * Devuelve el detalle completo de la cita y calcula en tiempo real si el
   * cliente
   * conserva o pierde su seña en caso de cancelar en ese instante.
   */
  @GetMapping("/{token}")
  public ResponseEntity<DetalleTurnoPublicoResponse> obtenerDetalle(@PathVariable String token) {
    return ResponseEntity.ok(autogestionService.obtenerDetallePorToken(token));
  }

  /**
   * Cancela el turno aplicando las reglas RN-04 (saldo a favor) o RN-05 (seña
   * retenida)
   * y libera el horario de inmediato para otros clientes.
   */
  @PatchMapping("/{token}/cancelar")
  public ResponseEntity<CancelacionTurnoResponse> cancelarTurno(@PathVariable String token) {
    return ResponseEntity.ok(autogestionService.cancelarTurnoPorToken(token));
  }
}