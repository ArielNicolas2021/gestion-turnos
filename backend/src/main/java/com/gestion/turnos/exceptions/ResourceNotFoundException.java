package com.gestion.turnos.exceptions;

/**
 * Excepción de dominio lanzada cuando una entidad (Servicio, Profesional,
 * Turno, etc.)
 * no existe en la base de datos o pertenece a otro comercio (tenant).
 *
 * Se mapea a HTTP 404 Not Found en GlobalExceptionHandler para proteger el
 * aislamiento
 * multi-tenant sin revelar si un ID pertenece a otro local.
 */
public class ResourceNotFoundException extends RuntimeException {

  public ResourceNotFoundException(String message) {
    super(message);
  }
}