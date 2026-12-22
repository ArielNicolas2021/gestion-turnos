package com.gestion.turnos.dtos.configuracion;

import com.gestion.turnos.models.enums.PasarelaPago;

/**
 * DTO de salida tras guardar y validar las credenciales de Mercado Pago.
 * Por seguridad, nunca devuelve el Access Token completo en claro: devuelve
 * una versión enmascarada (ej. "APP_USR-****1234") y los datos de la cuenta MP
 * verificada.
 */
public record ConfiguracionPagosResponse(
    boolean vinculado,
    PasarelaPago pasarelaActiva,
    String mpPublicKey,
    String mpAccessTokenEnmascarado,
    Long mercadoPagoUserId,
    String mercadoPagoNickname,
    String mensaje) {
}