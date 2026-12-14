package com.gestion.turnos.services;

import com.gestion.turnos.dtos.servicios.ServicioRequest;
import com.gestion.turnos.dtos.servicios.ServicioResponse;
import com.gestion.turnos.exceptions.ResourceNotFoundException;
import com.gestion.turnos.models.Comercio;
import com.gestion.turnos.models.Servicio;
import com.gestion.turnos.repositories.ComercioRepository;
import com.gestion.turnos.repositories.ServicioRepository;
import com.gestion.turnos.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Gestiona el catálogo de servicios y montos de seña de cada comercio (RF-02).
 * Todas las operaciones extraen el comercioId desde el JWT mediante
 * TenantContext.
 */
@Service
public class ServicioCatalogoService {

  private final ServicioRepository servicioRepository;
  private final ComercioRepository comercioRepository;
  private final TenantContext tenantContext;

  public ServicioCatalogoService(
      ServicioRepository servicioRepository,
      ComercioRepository comercioRepository,
      TenantContext tenantContext) {
    this.servicioRepository = servicioRepository;
    this.comercioRepository = comercioRepository;
    this.tenantContext = tenantContext;
  }

  @Transactional(readOnly = true)
  public List<ServicioResponse> listarMisServicios() {
    Long comercioId = tenantContext.getCurrentComercioId();
    return servicioRepository.findByComercioIdOrderByNombreAsc(comercioId)
        .stream()
        .map(ServicioResponse::fromEntity)
        .toList();
  }

  @Transactional
  public ServicioResponse crearServicio(ServicioRequest request) {
    validarReglasFinancieras(request);
    Long comercioId = tenantContext.getCurrentComercioId();

    // getReferenceById evita un SELECT innecesario si solo necesitamos la FK en el
    // INSERT
    Comercio comercioRef = comercioRepository.getReferenceById(comercioId);

    Servicio servicio = Servicio.builder()
        .comercio(comercioRef)
        .nombre(request.nombre().trim())
        .descripcionBreve(request.descripcionBreve() != null ? request.descripcionBreve().trim() : null)
        .duracionMinutos(request.duracionMinutos())
        .precioTotal(request.precioTotal())
        .montoSena(request.montoSena())
        .activo(true)
        .build();

    return ServicioResponse.fromEntity(servicioRepository.save(servicio));
  }

  @Transactional
  public ServicioResponse editarServicio(Long servicioId, ServicioRequest request) {
    validarReglasFinancieras(request);
    Long comercioId = tenantContext.getCurrentComercioId();

    Servicio servicio = servicioRepository.findByIdAndComercioId(servicioId, comercioId)
        .orElseThrow(() -> new ResourceNotFoundException("Servicio no encontrado en este comercio."));

    servicio.setNombre(request.nombre().trim());
    servicio.setDescripcionBreve(request.descripcionBreve() != null ? request.descripcionBreve().trim() : null);
    servicio.setDuracionMinutos(request.duracionMinutos());
    servicio.setPrecioTotal(request.precioTotal());
    servicio.setMontoSena(request.montoSena());

    return ServicioResponse.fromEntity(servicioRepository.save(servicio));
  }

  /**
   * Realiza un borrado lógico (desactivación) en lugar de DELETE físico.
   * Esto preserva la integridad referencial e histórica de turnos pasados o
   * futuros
   * que ya tenían asignado este servicio.
   */
  @Transactional
  public ServicioResponse cambiarEstadoServicio(Long servicioId, boolean activo) {
    Long comercioId = tenantContext.getCurrentComercioId();

    Servicio servicio = servicioRepository.findByIdAndComercioId(servicioId, comercioId)
        .orElseThrow(() -> new ResourceNotFoundException("Servicio no encontrado en este comercio."));

    servicio.setActivo(activo);
    return ServicioResponse.fromEntity(servicioRepository.save(servicio));
  }

  private void validarReglasFinancieras(ServicioRequest request) {
    if (request.montoSena().compareTo(request.precioTotal()) > 0) {
      throw new IllegalArgumentException("El monto de la seña no puede ser mayor al precio total del servicio.");
    }
  }
}