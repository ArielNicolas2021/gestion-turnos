package com.gestion.turnos.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * Manejador global de excepciones REST basado en el estándar RFC 9457
 * (ProblemDetail).
 * Centraliza los errores de negocio, validación, seguridad y búsqueda de
 * recursos.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

  /**
   * Se dispara cuando un recurso no existe o no pertenece al comercio autenticado
   * (404).
   */
  @ExceptionHandler(ResourceNotFoundException.class)
  public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
    ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    detail.setTitle("Recurso no encontrado");
    return detail;
  }

  /**
   * Se dispara ante incumplimientos de reglas de negocio (ej. seña > precio,
   * franjas horarias superpuestas, email duplicado) (409).
   */
  @ExceptionHandler(IllegalArgumentException.class)
  public ProblemDetail handleIllegalArgument(IllegalArgumentException ex) {
    ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    detail.setTitle("Conflicto en la solicitud");
    return detail;
  }

  /**
   * Se dispara cuando falla el login por email inexistente o contraseña
   * incorrecta (401).
   */
  @ExceptionHandler(BadCredentialsException.class)
  public ProblemDetail handleBadCredentials(BadCredentialsException ex) {
    ProblemDetail detail = ProblemDetail.forStatusAndDetail(
        HttpStatus.UNAUTHORIZED,
        "Email o contraseña incorrectos.");
    detail.setTitle("Autenticación fallida");
    return detail;
  }

  /**
   * Se dispara si se intenta acceder a un recurso sin contexto de tenant válido
   * (403).
   */
  @ExceptionHandler(AccessDeniedException.class)
  public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
    ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
    detail.setTitle("Acceso denegado");
    return detail;
  }

  /**
   * Captura los errores de Jakarta Validation (@NotBlank, @NotNull, @Positive,
   * etc.)
   * en los DTOs de entrada y devuelve el detalle por campo (400).
   */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
    String errores = ex.getBindingResult().getFieldErrors().stream()
        .map(err -> err.getField() + ": " + err.getDefaultMessage())
        .collect(Collectors.joining(", "));
    ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, errores);
    detail.setTitle("Error de validación");
    return detail;
  }
}