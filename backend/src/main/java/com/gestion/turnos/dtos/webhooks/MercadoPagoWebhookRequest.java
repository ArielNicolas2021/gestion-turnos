package com.gestion.turnos.dtos.webhooks;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Representa el payload JSON enviado por Mercado Pago en sus notificaciones
 * Webhook.
 * Se usa @JsonIgnoreProperties(ignoreUnknown = true) porque MP suele incluir
 * metadatos
 * adicionales (action, api_version, live_mode, user_id) que no necesitamos
 * procesar.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MercadoPagoWebhookRequest(
    Long id,
    String type,
    String action,
    WebhookData data) {
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record WebhookData(
      String id) {
  }
}