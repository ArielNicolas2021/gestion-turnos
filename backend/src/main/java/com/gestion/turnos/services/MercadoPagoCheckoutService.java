package com.gestion.turnos.services;

import com.gestion.turnos.models.Comercio;
import com.gestion.turnos.models.Turno;
import com.mercadopago.client.preference.*;
import com.mercadopago.core.MPRequestOptions;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.preference.Preference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Genera preferencias de pago en Mercado Pago Checkout Pro utilizando las
 * credenciales
 * propias de cada comercio (Multi-Tenant directo sin intermediación - RN-08).
 */
@Service
public class MercadoPagoCheckoutService {

  private final String frontendBaseUrl;
  private final String backendBaseUrl;

  public MercadoPagoCheckoutService(
      @Value("${app.urls.frontend-base:http://localhost:5173}") String frontendBaseUrl,
      @Value("${app.urls.backend-base:http://localhost:8080}") String backendBaseUrl) {
    this.frontendBaseUrl = frontendBaseUrl;
    this.backendBaseUrl = backendBaseUrl;
  }

  /**
   * Crea una Preference en Mercado Pago para cobrar la seña de un turno y
   * devuelve su initPoint.
   *
   * @param turno Turno recién persistido en estado PENDIENTE_PAGO
   * @return URL (init_point) donde el frontend debe redirigir al cliente para
   *         pagar
   */
  public String crearPreferenciaSena(Turno turno) {
    Comercio comercio = turno.getComercio();

    // Validar que el comercio haya vinculado su cuenta de Mercado Pago antes de
    // aceptar señas
    if (!comercio.tieneMercadoPagoConfigurado()) {
      throw new IllegalArgumentException(
          "El comercio aún no tiene configurada una cuenta de Mercado Pago para recibir señas.");
    }

    try {
      // Inyectamos el Access Token específico de ESTE comercio en MPRequestOptions.
      // Es vital usar MPRequestOptions por llamada (en vez de
      // MercadoPagoConfig.setAccessToken global)
      // para evitar colisiones entre distintos comercios en peticiones simultáneas
      // (Multi-Tenant).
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

      // Redirigimos al cliente a su enlace único de gestión /turno/{token} tras el
      // flujo de pago
      String urlGestionTurno = frontendBaseUrl + "/turno/" + turno.getTokenGestion();
      PreferenceBackUrlsRequest backUrls = PreferenceBackUrlsRequest.builder()
          .success(urlGestionTurno + "?pago=aprobado")
          .pending(urlGestionTurno + "?pago=pendiente")
          .failure(urlGestionTurno + "?pago=fallido")
          .build();

      ZoneOffset offsetArgentina = ZoneOffset.of("-03:00");
      OffsetDateTime fechaExpiracion = turno.getExpiraEn().atOffset(offsetArgentina);

      PreferenceRequest.PreferenceRequestBuilder requestBuilder = PreferenceRequest.builder()
          .items(List.of(item))
          .payer(payer)
          .backUrls(backUrls)
          .externalReference(turno.getId().toString())
          .expires(true)
          .expirationDateTo(fechaExpiracion);

      // Mercado Pago rechaza localhost/HTTP en auto_return y notification_url
      if (frontendBaseUrl.startsWith("https://")) {
        requestBuilder.autoReturn("approved");
      }
      if (backendBaseUrl.startsWith("https://")) {
        requestBuilder.notificationUrl(backendBaseUrl + "/api/public/webhooks/mercadopago?turnoId=" + turno.getId());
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
}