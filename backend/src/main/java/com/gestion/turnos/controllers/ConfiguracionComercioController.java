package com.gestion.turnos.controllers;

import com.gestion.turnos.dtos.admin.ActualizarConfiguracionNotificacionesRequest;
import com.gestion.turnos.dtos.admin.ConfiguracionNotificacionesResponse;
import com.gestion.turnos.security.TenantContext;
import com.gestion.turnos.services.ConfiguracionComercioService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/configuracion")
public class ConfiguracionComercioController {

  private final ConfiguracionComercioService configuracionComercioService;
  private final TenantContext tenantContext;

  public ConfiguracionComercioController(
      ConfiguracionComercioService configuracionComercioService,
      TenantContext tenantContext) {
    this.configuracionComercioService = configuracionComercioService;
    this.tenantContext = tenantContext;
  }

  @GetMapping("/notificaciones")
  public ResponseEntity<ConfiguracionNotificacionesResponse> obtener() {
    Long comercioId = tenantContext.getCurrentComercioId();
    return ResponseEntity.ok(
        configuracionComercioService.obtenerConfiguracionNotificaciones(comercioId));
  }

  @PutMapping("/notificaciones")
  public ResponseEntity<ConfiguracionNotificacionesResponse> actualizar(
      @Valid @RequestBody ActualizarConfiguracionNotificacionesRequest request) {
    Long comercioId = tenantContext.getCurrentComercioId();
    return ResponseEntity.ok(
        configuracionComercioService.actualizarTelefonoNotificaciones(comercioId, request));
  }
}