package com.gestion.turnos.controllers;

import com.gestion.turnos.dtos.publico.PerfilComercioPublicoResponse;
import com.gestion.turnos.services.ComercioPublicoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoint público de entrada cuando un cliente accede al enlace personalizado
 * del local
 * (ej. /api/public/barberia-el-clasico) para visualizar y elegir un servicio.
 */
@RestController
@RequestMapping("/api/public")
public class PublicComercioController {

  private final ComercioPublicoService comercioPublicoService;

  public PublicComercioController(ComercioPublicoService comercioPublicoService) {
    this.comercioPublicoService = comercioPublicoService;
  }

  /**
   * Devuelve el nombre del local, su política de cancelación y los servicios
   * activos
   * con duración en minutos, precio total y seña requerida.
   */
  @GetMapping("/{slug}")
  public ResponseEntity<PerfilComercioPublicoResponse> obtenerComercioYServicios(@PathVariable String slug) {
    return ResponseEntity.ok(comercioPublicoService.obtenerPerfilYServicios(slug));
  }
}