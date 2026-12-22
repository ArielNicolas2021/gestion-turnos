package com.gestion.turnos.services;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Cliente HTTP ligero (usando RestClient nativo de Spring) para verificar en
 * tiempo real
 * ante los servidores de Mercado Pago que el Access Token ingresado por el
 * comercio es auténtico.
 */
@Component
public class MercadoPagoValidationClient {

  private final RestClient restClient;

  public MercadoPagoValidationClient(RestClient.Builder restClientBuilder) {
    this.restClient = restClientBuilder
        .baseUrl("https://api.mercadopago.com")
        .build();
  }

  /**
   * Consulta /users/me con el Access Token provisto.
   * Lanza IllegalArgumentException si las credenciales son rechazadas por Mercado
   * Pago.
   */
  public MercadoPagoAccountInfo validarAccessToken(String accessToken) {
    try {
      MercadoPagoUserResponse response = restClient.get()
          .uri("/users/me")
          .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
          .retrieve()
          .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
            throw new IllegalArgumentException(
                "El Access Token de Mercado Pago es inválido o fue revocado.");
          })
          .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
            throw new IllegalStateException(
                "Mercado Pago no está disponible en este momento para validar las credenciales.");
          })
          .body(MercadoPagoUserResponse.class);

      if (response == null || response.id() == null) {
        throw new IllegalArgumentException("No se pudo verificar la cuenta de Mercado Pago.");
      }

      return new MercadoPagoAccountInfo(response.id(), response.nickname());
    } catch (IllegalArgumentException | IllegalStateException ex) {
      throw ex;
    } catch (RestClientException ex) {
      throw new IllegalStateException(
          "Error de comunicación al validar las credenciales con Mercado Pago.", ex);
    }
  }

  /**
   * Mapeo interno parcial de la respuesta JSON de GET /users/me de Mercado Pago.
   */
  private record MercadoPagoUserResponse(Long id, String nickname, String email) {
  }

  /**
   * Datos verificados de la cuenta receptora del comercio.
   */
  public record MercadoPagoAccountInfo(Long userId, String nickname) {
  }
}