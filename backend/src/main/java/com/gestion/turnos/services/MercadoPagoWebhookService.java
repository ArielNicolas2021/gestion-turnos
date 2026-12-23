package com.gestion.turnos.services;

import com.gestion.turnos.events.TurnoConfirmadoEvent;
import com.gestion.turnos.exceptions.ResourceNotFoundException;
import com.gestion.turnos.models.Comercio;
import com.gestion.turnos.models.Transaccion;
import com.gestion.turnos.models.Turno;
import com.gestion.turnos.models.enums.EstadoPago;
import com.gestion.turnos.models.enums.EstadoTurno;
import com.gestion.turnos.repositories.TransaccionRepository;
import com.gestion.turnos.repositories.TurnoRepository;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.core.MPRequestOptions;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.payment.Payment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Procesa las notificaciones Webhook de Mercado Pago de forma idempotente y
 * segura (RF-07, RN-01).
 *
 * Nunca confía ciegamente en el payload entrante: consulta directamente la API
 * oficial de Mercado Pago
 * utilizando el Access Token desencriptado del comercio dueño del turno para
 * verificar el estado
 * real ("approved"), el external_reference y el monto exacto abonado.
 */
@Service
public class MercadoPagoWebhookService {

  private static final Logger log = LoggerFactory.getLogger(MercadoPagoWebhookService.class);

  private final TurnoRepository turnoRepository;
  private final TransaccionRepository transaccionRepository;
  private final ApplicationEventPublisher eventPublisher;

  public MercadoPagoWebhookService(
      TurnoRepository turnoRepository,
      TransaccionRepository transaccionRepository,
      ApplicationEventPublisher eventPublisher) {
    this.turnoRepository = turnoRepository;
    this.transaccionRepository = transaccionRepository;
    this.eventPublisher = eventPublisher;
  }

  /**
   * Valida y acredita un pago reportado por Mercado Pago.
   *
   * @param paymentIdStr ID del pago en Mercado Pago (data.id)
   * @param turnoIdHint  ID del turno recibido en el query param de
   *                     notification_url
   */
  @Transactional
  public void procesarNotificacionPago(String paymentIdStr, Long turnoIdHint) {
    if (paymentIdStr == null || paymentIdStr.isBlank()) {
      log.warn("Webhook de Mercado Pago ignorado: paymentId vacío.");
      return;
    }

    // 1. Primera barrera de idempotencia: si este paymentId ya fue procesado con
    // éxito, salimos
    if (transaccionRepository.existsByExternalPaymentId(paymentIdStr)) {
      log.info("Webhook duplicado ignorado: el paymentId {} ya fue procesado previamente.", paymentIdStr);
      return;
    }

    if (turnoIdHint == null) {
      log.warn("Webhook recibido sin turnoId de referencia para paymentId {}.", paymentIdStr);
      return;
    }

    // 2. Adquirir bloqueo pesimista sobre el Turno para evitar condiciones de
    // carrera
    // si Mercado Pago envía 2 notificaciones simultáneas para el mismo pago
    Turno turno = turnoRepository.findByIdForUpdateWithDetails(turnoIdHint)
        .orElseThrow(() -> new ResourceNotFoundException("Turno no encontrado para Webhook: " + turnoIdHint));

    // 3. Segunda barrera de idempotencia dentro del lock: verificar si el turno ya
    // está CONFIRMADO
    if (turno.getEstado() == EstadoTurno.CONFIRMADO) {
      log.info("El turno {} ya se encuentra CONFIRMADO. Ignorando reintento de Webhook.", turno.getId());
      return;
    }

    Comercio comercio = turno.getComercio();
    if (!comercio.tieneMercadoPagoConfigurado()) {
      throw new IllegalStateException("El comercio " + comercio.getId() + " no tiene credenciales de MP activas.");
    }

    // 4. Consultar la API oficial de Mercado Pago usando el Access Token del
    // comercio (RN-08)
    Payment payment = consultarPagoEnMercadoPago(paymentIdStr, comercio.getMpAccessToken());

    // 5. Validar que el external_reference devuelto por MP coincida con el turno
    if (payment.getExternalReference() == null
        || !payment.getExternalReference().equals(turno.getId().toString())) {
      log.error(
          "Discrepancia de external_reference en Webhook: esperado turno {}, recibido {}.",
          turno.getId(), payment.getExternalReference());
      throw new IllegalArgumentException("El pago no corresponde al turno indicado.");
    }

    // 6. Verificar estado real en Mercado Pago ("approved")
    if (!"approved".equalsIgnoreCase(payment.getStatus())) {
      log.info(
          "Pago {} para turno {} en estado '{}' (aún no aprobado). No se confirma el turno.",
          paymentIdStr, turno.getId(), payment.getStatus());
      return;
    }

    // 7. Validar que el monto abonado coincida con el monto de seña registrado en
    // la Transaccion
    Transaccion transaccion = transaccionRepository.findByTurnoId(turno.getId())
        .orElseThrow(() -> new IllegalStateException(
            "No existe registro de Transaccion pendiente para el turno " + turno.getId()));

    if (transaccion.getEstado() == EstadoPago.APROBADO) {
      log.info("La transacción del turno {} ya figura APROBADA.", turno.getId());
      return;
    }

    BigDecimal montoPagado = payment.getTransactionAmount();
    if (montoPagado == null || montoPagado.compareTo(transaccion.getMonto()) < 0) {
      log.error(
          "Monto insuficiente en pago {} para turno {}: esperado ${}, recibido ${}.",
          paymentIdStr, turno.getId(), transaccion.getMonto(), montoPagado);
      throw new IllegalArgumentException("El monto abonado en Mercado Pago no coincide con la seña exigida.");
    }

    // 8. Actualizar Transaccion a APROBADO y Turno a CONFIRMADO atómicamente
    // (RN-01)
    transaccion.setExternalPaymentId(paymentIdStr);
    transaccion.setEstado(EstadoPago.APROBADO);
    transaccion.setFechaPago(LocalDateTime.now());
    transaccionRepository.save(transaccion);

    turno.setEstado(EstadoTurno.CONFIRMADO);
    turno.setExpiraEn(null); // Ya pagó: eliminamos el vencimiento temporal de 15 minutos
    turnoRepository.save(turno);

    // 9. Publicar evento asíncrono (se ejecuta AFTER_COMMIT en un Virtual Thread)
    eventPublisher.publishEvent(new TurnoConfirmadoEvent(
        turno.getId(),
        comercio.getNombreComercial(),
        comercio.getTelefonoNotificaciones(),
        comercio.getEmail(),
        turno.getCliente().getNombreCompleto(),
        turno.getCliente().getTelefonoWhatsapp(),
        turno.getCliente().getEmail(),
        turno.getServicio().getNombre(),
        turno.getProfesional().getNombre(),
        turno.getFecha(),
        turno.getHoraInicio(),
        "Seña pagada ($" + montoPagado + ")",
        turno.getTokenGestion()));
    log.info(
        "Turno {} CONFIRMADO exitosamente tras acreditar pago {} por ${}.",
        turno.getId(), paymentIdStr, montoPagado);
  }

  /**
   * Consulta los datos reales del pago en los servidores de Mercado Pago
   * utilizando
   * MPRequestOptions aislado por comercio.
   */
  private Payment consultarPagoEnMercadoPago(String paymentIdStr, String mpAccessToken) {
    try {
      Long paymentId = Long.parseLong(paymentIdStr);
      MPRequestOptions requestOptions = MPRequestOptions.builder()
          .accessToken(mpAccessToken)
          .build();

      PaymentClient paymentClient = new PaymentClient();
      return paymentClient.get(paymentId, requestOptions);

    } catch (NumberFormatException ex) {
      throw new IllegalArgumentException("El paymentId recibido no es numérico: " + paymentIdStr);
    } catch (MPApiException apiEx) {
      throw new IllegalStateException(
          "Error al consultar el pago " + paymentIdStr + " en Mercado Pago: "
              + apiEx.getApiResponse().getContent(),
          apiEx);
    } catch (MPException ex) {
      throw new IllegalStateException(
          "Error de conexión con el SDK de Mercado Pago al consultar el pago " + paymentIdStr,
          ex);
    }
  }
}