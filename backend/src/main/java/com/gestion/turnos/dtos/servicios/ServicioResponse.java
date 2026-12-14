package com.gestion.turnos.dtos.servicios;

import com.gestion.turnos.models.Servicio;
import java.math.BigDecimal;

/**
 * DTO de salida con los datos públicos/administrativos de un servicio.
 */
public record ServicioResponse(
    Long id,
    String nombre,
    String descripcionBreve,
    Integer duracionMinutos,
    BigDecimal precioTotal,
    BigDecimal montoSena,
    Boolean activo) {
  /**
   * Mapper estático directo desde la entidad JPA para evitar sobrecarga de
   * librerías
   * en mapeos planos.
   */
  public static ServicioResponse fromEntity(Servicio servicio) {
    return new ServicioResponse(
        servicio.getId(),
        servicio.getNombre(),
        servicio.getDescripcionBreve(),
        servicio.getDuracionMinutos(),
        servicio.getPrecioTotal(),
        servicio.getMontoSena(),
        servicio.getActivo());
  }
}