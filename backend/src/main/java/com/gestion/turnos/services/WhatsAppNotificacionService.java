package com.gestion.turnos.services;

import com.gestion.turnos.utils.TelefonoNormalizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
@ConditionalOnProperty(name = "app.notificaciones.provider", havingValue = "whatsapp")
public class WhatsAppNotificacionService implements NotificacionService {

  private static final Logger log = LoggerFactory.getLogger(WhatsAppNotificacionService.class);

  private final RestClient restClient;
  private final String phoneNumberId;

  public WhatsAppNotificacionService(
      @Value("${app.notificaciones.whatsapp.api-url:https://graph.facebook.com/v21.0}") String apiUrl,
      @Value("${app.notificaciones.whatsapp.phone-number-id}") String phoneNumberId,
      @Value("${app.notificaciones.whatsapp.access-token}") String accessToken) {
    this.phoneNumberId = phoneNumberId;
    this.restClient = RestClient.builder()
        .baseUrl(apiUrl)
        .defaultHeader("Authorization", "Bearer " + accessToken)
        .build();
  }

  @Override
  public void enviarMensaje(String telefonoDestino, String emailDestino, String asunto, String cuerpo) {
    String to = TelefonoNormalizer.normalizarArgentina(telefonoDestino);

    Map<String, Object> payload = Map.of(
        "messaging_product", "whatsapp",
        "to", to,
        "type", "text",
        "text", Map.of("body", cuerpo));

    restClient.post()
        .uri("/{phoneNumberId}/messages", phoneNumberId)
        .contentType(MediaType.APPLICATION_JSON)
        .body(payload)
        .retrieve()
        .toBodilessEntity();

    log.info("[WHATSAPP-ENVIADO] Mensaje enviado a {} (asunto='{}')", to, asunto);
  }
}