package com.gestion.turnos.controllers;

import com.gestion.turnos.dtos.configuracion.ConfiguracionPagosResponse;
import com.gestion.turnos.dtos.configuracion.ConfigurarPagosRequest;
import com.gestion.turnos.services.ConfiguracionPagosService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints administrativos para configurar la pasarela de cobro directo del
 * comercio (RN-08).
 */
@RestController
@RequestMapping("/api/admin/configuracion/pagos")
public class AdminConfiguracionPagosController {

  private final ConfiguracionPagosService configuracionPagosService;

  public AdminConfiguracionPagosController(ConfiguracionPagosService configuracionPagosService) {
    this.configuracionPagosService = configuracionPagosService;
  }

  /**
   * Consulta si el comercio ya tiene Mercado Pago vinculado y devuelve su Public
   * Key
   * junto con el Access Token enmascarado.
   */
  @GetMapping
  public ResponseEntity<ConfiguracionPagosResponse> obtenerConfiguracion() {
    return ResponseEntity.ok(configuracionPagosService.obtenerEstadoPagos());
  }

  /**
   * Valida las credenciales contra Mercado Pago y las guarda encriptadas en la
   * base de datos.
   */
  @PutMapping
  public ResponseEntity<ConfiguracionPagosResponse> guardarYValidar(
      @Valid @RequestBody ConfigurarPagosRequest request) {
    return ResponseEntity.ok(configuracionPagosService.guardarYValidarCredenciales(request));
  }
}