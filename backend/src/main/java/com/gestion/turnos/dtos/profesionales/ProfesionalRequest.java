package com.gestion.turnos.dtos.profesionales;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para dar de alta o actualizar un profesional/recurso de
 * atención (RF-03).
 */
public record ProfesionalRequest(
    @NotBlank(message = "El nombre del profesional es obligatorio") @Size(max = 100, message = "El nombre no puede superar los 100 caracteres") String nombre,

    @Size(max = 100, message = "La especialidad no puede superar los 100 caracteres") String especialidad) {
}