package com.gestion.turnos.controllers;

import com.gestion.turnos.dtos.webhooks.MercadoPagoWebhookRequest;
import com.gestion.turnos.services.MercadoPagoWebhookService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoint público receptor de notificaciones Webhook de Mercado Pago (RF-07).
 * Permitido sin autenticación JWT en SecurityConfig bajo /api/public/**.
 */
@RestController
@RequestMapping("/api/public/webhooks")
public class MercadoPagoWebhookController {

  private static final Logger log = LoggerFactory.getLogger(MercadoPagoWebhookController.class);

  private final MercadoPagoWebhookService webhookService;

  public MercadoPagoWebhookController(MercadoPagoWebhookService webhookService) {
    this.webhookService = webhookService;
  }

  /**
   * Recibe eventos de Mercado Pago, filtra únicamente los de tipo "payment"
   * y delega la verificación y confirmación idempotente al servicio.
   *
   * Mercado Pago exige una respuesta HTTP 200/201 rápida para dar por recibida la
   * notificación.
   */
  @PostMapping("/mercadopago")
  public ResponseEntity<Void> recibirNotificacion(
      @RequestParam(name = "turnoId", required = false) Long turnoId,
      @RequestParam(name = "type", required = false) String queryType,
      @RequestParam(name = "topic", required = false) String queryTopic,
      @RequestParam(name = "data.id", required = false) String queryDataId,
      @RequestParam(name = "id", required = false) String queryId,
      @RequestBody(required = false) MercadoPagoWebhookRequest body) {
    // Determinar el tipo de evento (puede venir en el JSON body o en query params)
    String tipoEvento = (body != null && body.type() != null)
        ? body.type()
        : (queryType != null ? queryType : queryTopic);

    // Solo procesamos eventos de tipo "payment"; otros tópicos (ej. merchant_order)
    // se responden 200 OK
    if (!"payment".equalsIgnoreCase(tipoEvento)) {
      log.debug("Evento Webhook de Mercado Pago ignorado (tipo: {}).", tipoEvento);
      return ResponseEntity.ok().build();
    }

    // Extraer el paymentId desde data.id del body o desde los query params
    String paymentId = null;
    if (body != null && body.data() != null && body.data().id() != null) {
      paymentId = body.data().id();
    } else if (queryDataId != null) {
      paymentId = queryDataId;
    } else if (queryId != null) {
      paymentId = queryId;
    }

    webhookService.procesarNotificacionPago(paymentId, turnoId);
    return ResponseEntity.ok().build();
  }
}