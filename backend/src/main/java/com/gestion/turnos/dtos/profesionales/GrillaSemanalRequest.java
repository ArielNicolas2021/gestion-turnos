package com.gestion.turnos.dtos.profesionales;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/**
 * Contenedor para actualizar la grilla semanal completa de un profesional en
 * una sola petición.
 */
public record GrillaSemanalRequest(
    @NotEmpty(message = "Debe enviar al menos una franja horaria") @Valid List<FranjaHorariaRequest> franjas) {
}