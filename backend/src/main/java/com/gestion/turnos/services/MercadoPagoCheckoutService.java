package com.gestion.turnos.services;

import com.gestion.turnos.models.Comercio;
import com.gestion.turnos.models.Turno;
import com.mercadopago.client.preference.PreferenceBackUrlsRequest;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferencePayerRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.core.MPRequestOptions;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.preference.Preference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Genera preferencias de pago en Mercado Pago Checkout Pro utilizando las
 * credenciales propias de cada comercio (Multi-Tenant directo - RN-08).
 */
@Service
public class MercadoPagoCheckoutService {

  private static final Logger log = LoggerFactory.getLogger(MercadoPagoCheckoutService.class);
  private static final ZoneOffset OFFSET_ARGENTINA = ZoneOffset.of("-03:00");

  private final String frontendBaseUrl;
  private final String backendBaseUrl;

  public MercadoPagoCheckoutService(
      @Value("${app.urls.frontend-base:https://undertook-culminate-rename.ngrok-free.dev/}") String frontendBaseUrl,
      @Value("${app.urls.backend-base:https://undertook-culminate-rename.ngrok-free.dev/}") String backendBaseUrl) {
    this.frontendBaseUrl = normalizarUrl(frontendBaseUrl);
    this.backendBaseUrl = normalizarUrl(backendBaseUrl);
    log.info("MercadoPagoCheckoutService inicializado -> frontendBaseUrl={}, backendBaseUrl={}",
        this.frontendBaseUrl, this.backendBaseUrl);
  }

  /**
   * Crea una Preference en Mercado Pago para cobrar la seña de un turno y
   * devuelve su initPoint.
   */
  public String crearPreferenciaSena(Turno turno) {
    Comercio comercio = turno.getComercio();

    if (!comercio.tieneMercadoPagoConfigurado()) {
      throw new IllegalArgumentException(
          "El comercio aún no tiene configurada una cuenta de Mercado Pago para recibir señas.");
    }

    try {
      // Usamos MPRequestOptions por llamada para evitar colisiones entre comercios
      // (Multi-Tenant)
      MPRequestOptions requestOptions = MPRequestOptions.builder()
          .accessToken(comercio.getMpAccessToken())
          .build();

      PreferenceItemRequest item = PreferenceItemRequest.builder()
          .id(turno.getServicio().getId().toString())
          .title("Seña: " + turno.getServicio().getNombre() + " - " + comercio.getNombreComercial())
          .description("Reserva para el " + turno.getFecha() + " a las " + turno.getHoraInicio())
          .quantity(1)
          .currencyId("ARS")
          .unitPrice(turno.getServicio().getMontoSena())
          .build();

      PreferencePayerRequest payer = PreferencePayerRequest.builder()
          .name(turno.getCliente().getNombreCompleto())
          .email(turno.getCliente().getEmail())
          .build();

      String urlExito = frontendBaseUrl + "/reserva/exito?token=" + turno.getTokenGestion();
      String urlPendiente = frontendBaseUrl + "/reserva/exito?token=" + turno.getTokenGestion() + "&estado=pendiente";
      String urlError = frontendBaseUrl + "/reserva/error?token=" + turno.getTokenGestion();

      PreferenceBackUrlsRequest backUrls = PreferenceBackUrlsRequest.builder()
          .success(urlExito)
          .pending(urlPendiente)
          .failure(urlError)
          .build();

      OffsetDateTime fechaExpiracion = turno.getExpiraEn().atOffset(OFFSET_ARGENTINA);

      PreferenceRequest.PreferenceRequestBuilder requestBuilder = PreferenceRequest.builder()
          .items(List.of(item))
          .payer(payer)
          .backUrls(backUrls)
          .externalReference(turno.getId().toString())
          .expires(true)
          .expirationDateTo(fechaExpiracion);

      boolean autoReturnActivo = frontendBaseUrl.startsWith("https://");
      if (autoReturnActivo) {
        requestBuilder.autoReturn("approved");
      } else {
        log.warn("autoReturn OMITIDO para turno {}: frontendBaseUrl ({}) no usa HTTPS.",
            turno.getId(), frontendBaseUrl);
      }

      if (backendBaseUrl.startsWith("https://")) {
        String notificationUrl = backendBaseUrl
            + "/api/public/webhooks/mercadopago?turnoId=" + turno.getId()
            + "&source_news=webhooks";
        requestBuilder.notificationUrl(notificationUrl);
        log.info("Preference turno {} -> backUrlSuccess={}, autoReturn=approved, notificationUrl={}",
            turno.getId(), urlExito, notificationUrl);
      } else {
        log.warn("notificationUrl OMITIDA para turno {}: backendBaseUrl ({}) no usa HTTPS.",
            turno.getId(), backendBaseUrl);
      }

      PreferenceClient client = new PreferenceClient();
      Preference preference = client.create(requestBuilder.build(), requestOptions);

      return preference.getInitPoint();
    } catch (MPApiException apiEx) {
      throw new IllegalStateException(
          "Error de Mercado Pago al generar el link de pago: " + apiEx.getApiResponse().getContent(),
          apiEx);
    } catch (MPException ex) {
      throw new IllegalStateException(
          "No se pudo conectar con Mercado Pago para generar la preferencia de pago.",
          ex);
    }
  }

  private String normalizarUrl(String url) {
    if (url == null) {
      return "";
    }
    String limpia = url.trim();
    while (limpia.endsWith("/")) {
      limpia = limpia.substring(0, limpia.length() - 1);
    }
    return limpia;
  }
}