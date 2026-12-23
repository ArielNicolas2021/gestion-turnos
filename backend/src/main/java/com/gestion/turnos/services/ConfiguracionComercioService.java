package com.gestion.turnos.services;

import com.gestion.turnos.dtos.admin.ActualizarConfiguracionNotificacionesRequest;
import com.gestion.turnos.dtos.admin.ConfiguracionNotificacionesResponse;
import com.gestion.turnos.exceptions.ResourceNotFoundException;
import com.gestion.turnos.models.Comercio;
import com.gestion.turnos.repositories.ComercioRepository;
import com.gestion.turnos.utils.TelefonoNormalizer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConfiguracionComercioService {

  private final ComercioRepository comercioRepository;

  public ConfiguracionComercioService(ComercioRepository comercioRepository) {
    this.comercioRepository = comercioRepository;
  }

  @Transactional(readOnly = true)
  public ConfiguracionNotificacionesResponse obtenerConfiguracionNotificaciones(Long comercioId) {
    Comercio comercio = comercioRepository.findById(comercioId)
        .orElseThrow(() -> new ResourceNotFoundException("Comercio no encontrado."));

    return new ConfiguracionNotificacionesResponse(
        comercio.getId(),
        comercio.getNombreComercial(),
        comercio.getTelefonoNotificaciones());
  }

  @Transactional
  public ConfiguracionNotificacionesResponse actualizarTelefonoNotificaciones(
      Long comercioId,
      ActualizarConfiguracionNotificacionesRequest request) {
    Comercio comercio = comercioRepository.findById(comercioId)
        .orElseThrow(() -> new ResourceNotFoundException("Comercio no encontrado."));

    // Valida código de área y normaliza a formato internacional E.164 sin '+' (ej:
    // 5491123456789)
    String telefonoNormalizado = TelefonoNormalizer.normalizarArgentina(request.telefonoNotificaciones());

    comercio.setTelefonoNotificaciones(telefonoNormalizado);
    comercioRepository.save(comercio);

    return new ConfiguracionNotificacionesResponse(
        comercio.getId(),
        comercio.getNombreComercial(),
        comercio.getTelefonoNotificaciones());
  }
}