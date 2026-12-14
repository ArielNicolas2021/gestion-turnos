package com.gestion.turnos.controllers;

import com.gestion.turnos.dtos.servicios.ServicioRequest;
import com.gestion.turnos.dtos.servicios.ServicioResponse;
import com.gestion.turnos.services.ServicioCatalogoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Endpoints administrativos para gestión del catálogo de servicios (RF-02).
 * Protegidos automáticamente bajo /api/admin/** por SecurityConfig.
 */
@RestController
@RequestMapping("/api/admin/servicios")
public class AdminServicioController {

  private final ServicioCatalogoService servicioService;

  public AdminServicioController(ServicioCatalogoService servicioService) {
    this.servicioService = servicioService;
  }

  @GetMapping
  public ResponseEntity<List<ServicioResponse>> listar() {
    return ResponseEntity.ok(servicioService.listarMisServicios());
  }

  @PostMapping
  public ResponseEntity<ServicioResponse> crear(@Valid @RequestBody ServicioRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(servicioService.crearServicio(request));
  }

  @PutMapping("/{id}")
  public ResponseEntity<ServicioResponse> editar(
      @PathVariable Long id,
      @Valid @RequestBody ServicioRequest request) {
    return ResponseEntity.ok(servicioService.editarServicio(id, request));
  }

  @PatchMapping("/{id}/desactivar")
  public ResponseEntity<ServicioResponse> desactivar(@PathVariable Long id) {
    return ResponseEntity.ok(servicioService.cambiarEstadoServicio(id, false));
  }

  @PatchMapping("/{id}/activar")
  public ResponseEntity<ServicioResponse> activar(@PathVariable Long id) {
    return ResponseEntity.ok(servicioService.cambiarEstadoServicio(id, true));
  }
}