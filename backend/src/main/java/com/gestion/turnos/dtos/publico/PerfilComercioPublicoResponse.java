package com.gestion.turnos.dtos.publico;

import com.gestion.turnos.dtos.servicios.ServicioResponse;
import com.gestion.turnos.models.Comercio;

import java.util.List;

/**
 * DTO de salida público con los datos esenciales del comercio y su catálogo
 * de servicios activos disponibles para reservar (Módulo 3: Motor de Reservas
 * Públicas).
 * Omite datos sensibles del tenant como email, passwordHash o credenciales de
 * pasarela.
 */
public record PerfilComercioPublicoResponse(
    String nombreComercial,
    String slugUrl,
    Integer horasMinimasCancelacion,
    List<ServicioResponse> servicios) {
  public static PerfilComercioPublicoResponse fromEntity(
      Comercio comercio,
      List<ServicioResponse> serviciosActivos) {
    return new PerfilComercioPublicoResponse(
        comercio.getNombreComercial(),
        comercio.getSlugUrl(),
        comercio.getHorasMinimasCancelacion(),
        serviciosActivos);
  }
}