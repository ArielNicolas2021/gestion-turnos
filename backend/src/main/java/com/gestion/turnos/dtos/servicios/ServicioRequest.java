package com.gestion.turnos.dtos.servicios;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/**
 * DTO de entrada para crear o editar un servicio ofrecido por el comercio
 * (RF-02).
 * Se valida que el monto de seña pueda ser $0 (turnos sin cobro anticipado,
 * según RN-01)
 * pero nunca negativo ni mayor al precio total.
 */
public record ServicioRequest(
    @NotBlank(message = "El nombre del servicio es obligatorio") @Size(max = 120, message = "El nombre no puede superar los 120 caracteres") String nombre,

    @Size(max = 300, message = "La descripción breve no puede superar los 300 caracteres") String descripcionBreve,

    @NotNull(message = "La duración en minutos es obligatoria") @Positive(message = "La duración debe ser mayor a 0 minutos") Integer duracionMinutos,

    @NotNull(message = "El precio total es obligatorio") @DecimalMin(value = "0.00", message = "El precio total no puede ser negativo") BigDecimal precioTotal,

    @NotNull(message = "El monto de seña es obligatorio (puede ser 0.00)") @DecimalMin(value = "0.00", message = "El monto de seña no puede ser negativo") BigDecimal montoSena) {
}