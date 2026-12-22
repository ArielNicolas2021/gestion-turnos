package com.gestion.turnos.dtos.configuracion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para vincular o actualizar las credenciales de Mercado Pago
 * del comercio autenticado (RN-08).
 */
public record ConfigurarPagosRequest(
    @NotBlank(message = "El Access Token de Mercado Pago es obligatorio") @Size(max = 255, message = "El Access Token excede la longitud permitida") String mpAccessToken,

    @NotBlank(message = "La Public Key de Mercado Pago es obligatoria") @Size(max = 255, message = "La Public Key excede la longitud permitida") String mpPublicKey) {
}