package com.gestion.turnos.controllers;

import com.gestion.turnos.dtos.publico.CancelacionTurnoResponse;
import com.gestion.turnos.dtos.publico.DetalleTurnoPublicoResponse;
import com.gestion.turnos.dtos.publico.ReprogramacionTurnoResponse;
import com.gestion.turnos.dtos.publico.ReprogramarTurnoRequest;
import com.gestion.turnos.services.AutogestionTurnoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador público de autogestión para que el cliente final consulte,
 * cancele o reprograme su reserva mediante su token único (RF-08, RF-09,
 * RN-06).
 */
@RestController
@RequestMapping("/api/public/turnos")
public class PublicAutogestionController {

  private final AutogestionTurnoService autogestionService;

  public PublicAutogestionController(AutogestionTurnoService autogestionService) {
    this.autogestionService = autogestionService;
  }

  @GetMapping("/{token}")
  public ResponseEntity<DetalleTurnoPublicoResponse> obtenerDetalle(@PathVariable String token) {
    return ResponseEntity.ok(autogestionService.obtenerDetallePorToken(token));
  }

  @PatchMapping("/{token}/cancelar")
  public ResponseEntity<CancelacionTurnoResponse> cancelarTurno(@PathVariable String token) {
    return ResponseEntity.ok(autogestionService.cancelarTurnoPorToken(token));
  }

  /**
   * Reprograma un turno confirmado por única vez conservando la seña abonada
   * (RN-06).
   */
  @PatchMapping("/{token}/reprogramar")
  public ResponseEntity<ReprogramacionTurnoResponse> reprogramarTurno(
      @PathVariable String token,
      @Valid @RequestBody ReprogramarTurnoRequest request) {
    return ResponseEntity.ok(autogestionService.reprogramarTurnoPorToken(token, request));
  }
}