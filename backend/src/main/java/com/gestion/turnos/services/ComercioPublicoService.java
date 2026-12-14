package com.gestion.turnos.services;

import com.gestion.turnos.dtos.publico.PerfilComercioPublicoResponse;
import com.gestion.turnos.dtos.servicios.ServicioResponse;
import com.gestion.turnos.exceptions.ResourceNotFoundException;
import com.gestion.turnos.models.Comercio;
import com.gestion.turnos.repositories.ComercioRepository;
import com.gestion.turnos.repositories.ServicioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Servicio de lectura pública para la página inicial de reservas de cada
 * comercio.
 * Expone de forma segura los datos públicos del local y su oferta activa de
 * servicios.
 */
@Service
public class ComercioPublicoService {

  private final ComercioRepository comercioRepository;
  private final ServicioRepository servicioRepository;

  public ComercioPublicoService(
      ComercioRepository comercioRepository,
      ServicioRepository servicioRepository) {
    this.comercioRepository = comercioRepository;
    this.servicioRepository = servicioRepository;
  }

  /**
   * Obtiene el perfil público del comercio identificado por su slug único
   * junto con la lista de servicios activos (duración, precio y monto de seña).
   */
  @Transactional(readOnly = true)
  public PerfilComercioPublicoResponse obtenerPerfilYServicios(String slug) {
    Comercio comercio = comercioRepository.findBySlugUrl(slug)
        .orElseThrow(() -> new ResourceNotFoundException("El comercio solicitado no existe."));

    List<ServicioResponse> serviciosActivos = servicioRepository
        .findByComercioIdAndActivoTrueOrderByNombreAsc(comercio.getId())
        .stream()
        .map(ServicioResponse::fromEntity)
        .toList();

    return PerfilComercioPublicoResponse.fromEntity(comercio, serviciosActivos);
  }
}