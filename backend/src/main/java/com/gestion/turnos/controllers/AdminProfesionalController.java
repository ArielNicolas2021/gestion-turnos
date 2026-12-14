package com.gestion.turnos.controllers;

import com.gestion.turnos.dtos.profesionales.*;
import com.gestion.turnos.services.ProfesionalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Endpoints administrativos para gestión de profesionales y su grilla semanal
 * (RF-03).
 * Protegidos automáticamente bajo /api/admin/** por SecurityConfig.
 */
@RestController
@RequestMapping("/api/admin/profesionales")
public class AdminProfesionalController {

  private final ProfesionalService profesionalService;

  public AdminProfesionalController(ProfesionalService profesionalService) {
    this.profesionalService = profesionalService;
  }

  @GetMapping
  public ResponseEntity<List<ProfesionalResponse>> listar() {
    return ResponseEntity.ok(profesionalService.listarMisProfesionales());
  }

  @PostMapping
  public ResponseEntity<ProfesionalResponse> crear(@Valid @RequestBody ProfesionalRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(profesionalService.crearProfesional(request));
  }

  @PutMapping("/{id}")
  public ResponseEntity<ProfesionalResponse> editar(
      @PathVariable Long id,
      @Valid @RequestBody ProfesionalRequest request) {
    return ResponseEntity.ok(profesionalService.editarProfesional(id, request));
  }

  @PatchMapping("/{id}/desactivar")
  public ResponseEntity<ProfesionalResponse> desactivar(@PathVariable Long id) {
    return ResponseEntity.ok(profesionalService.cambiarEstadoProfesional(id, false));
  }

  @GetMapping("/{id}/horarios")
  public ResponseEntity<List<DisponibilidadResponse>> obtenerGrillaSemanal(@PathVariable Long id) {
    return ResponseEntity.ok(profesionalService.obtenerGrillaSemanal(id));
  }

  /**
   * Reemplaza la grilla horaria semanal completa del profesional (días 0 a 6).
   */
  @PutMapping("/{id}/horarios")
  public ResponseEntity<List<DisponibilidadResponse>> configurarGrillaSemanal(
      @PathVariable Long id,
      @Valid @RequestBody GrillaSemanalRequest request) {
    return ResponseEntity.ok(profesionalService.configurarGrillaSemanal(id, request));
  }
}