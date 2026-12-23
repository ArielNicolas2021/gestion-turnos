package com.gestion.turnos.listeners;

import com.gestion.turnos.events.TurnoCanceladoEvent;
import com.gestion.turnos.events.TurnoConfirmadoEvent;
import com.gestion.turnos.events.TurnoReprogramadoEvent;
import com.gestion.turnos.services.NotificacionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.format.DateTimeFormatter;

@Component
public class TurnoNotificacionListener {

  private static final Logger log = LoggerFactory.getLogger(TurnoNotificacionListener.class);
  private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
  private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

  private final NotificacionService notificacionService;
  private final String frontendBaseUrl;

  public TurnoNotificacionListener(
      NotificacionService notificacionService,
      @Value("${app.urls.frontend-base:http://localhost:5173}") String frontendBaseUrl) {
    this.notificacionService = notificacionService;
    this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
  }

  @Async("notificacionExecutor")
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onTurnoConfirmado(TurnoConfirmadoEvent event) {
    String fecha = event.fecha().format(FORMATO_FECHA);
    String hora = event.horaInicio().format(FORMATO_HORA);
    String urlGestion = frontendBaseUrl + "/turno/" + event.tokenGestion();

    // 1. Notificación al cliente (RF-08)
    String mensajeCliente = """
        Hola %s! Tu turno en %s quedó CONFIRMADO.
        Servicio: %s
        Profesional: %s
        Fecha y hora: %s a las %s hs
        Estado de seña: %s
        Gestionar, reprogramar o cancelar: %s
        """.formatted(
        event.clienteNombre(), event.nombreComercio(),
        event.servicioNombre(), event.profesionalNombre(),
        fecha, hora, event.estadoSena(), urlGestion);
    enviarSeguro(event.turnoId(), event.clienteTelefono(), event.clienteEmail(),
        "Turno confirmado - " + event.nombreComercio(), mensajeCliente);

    // 2. Notificación al dueño del comercio (RF-10)
    String mensajeDueno = """
        Nueva reserva CONFIRMADA en %s.
        Cliente: %s (%s)
        Servicio: %s
        Profesional: %s
        Fecha y hora: %s a las %s hs
        Estado de seña: %s
        """.formatted(
        event.nombreComercio(), event.clienteNombre(), event.clienteTelefono(),
        event.servicioNombre(), event.profesionalNombre(),
        fecha, hora, event.estadoSena());
    notificarComercio(event.turnoId(), event.comercioTelefono(), event.comercioEmail(),
        "Nuevo turno confirmado - " + event.nombreComercio(), mensajeDueno);
  }

  @Async("notificacionExecutor")
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onTurnoCancelado(TurnoCanceladoEvent event) {
    String fecha = event.fecha().format(FORMATO_FECHA);
    String hora = event.horaInicio().format(FORMATO_HORA);

    // 1. Notificación al cliente
    String mensajeCliente = """
        Hola %s, tu turno en %s del %s a las %s hs (%s) fue CANCELADO.
        Detalle: %s
        """.formatted(
        event.clienteNombre(), event.nombreComercio(),
        fecha, hora, event.servicioNombre(), event.motivo());
    enviarSeguro(event.turnoId(), event.clienteTelefono(), event.clienteEmail(),
        "Turno cancelado - " + event.nombreComercio(), mensajeCliente);

    // 2. Notificación al dueño del comercio (RF-10)
    String mensajeDueno = """
        Turno CANCELADO en %s.
        Cliente: %s (%s)
        Servicio: %s
        Profesional: %s
        Fecha y hora: %s a las %s hs
        Estado de seña: %s
        El horario ya quedó libre en la agenda.
        """.formatted(
        event.nombreComercio(), event.clienteNombre(), event.clienteTelefono(),
        event.servicioNombre(), event.profesionalNombre(),
        fecha, hora, event.detalleSenaDueno());
    notificarComercio(event.turnoId(), event.comercioTelefono(), event.comercioEmail(),
        "Turno cancelado - " + event.nombreComercio(), mensajeDueno);
  }

  @Async("notificacionExecutor")
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onTurnoReprogramado(TurnoReprogramadoEvent event) {
    String fechaAntes = event.fechaAnterior().format(FORMATO_FECHA);
    String horaAntes = event.horaAnterior().format(FORMATO_HORA);
    String fechaNueva = event.nuevaFecha().format(FORMATO_FECHA);
    String horaNueva = event.nuevaHoraInicio().format(FORMATO_HORA);
    String urlGestion = frontendBaseUrl + "/turno/" + event.tokenGestion();

    // 1. Notificación al cliente
    String mensajeCliente = """
        Hola %s! Tu turno en %s fue REPROGRAMADO.
        Antes: %s a las %s hs
        Ahora: %s a las %s hs (%s con %s)
        Gestionar: %s
        """.formatted(
        event.clienteNombre(), event.nombreComercio(),
        fechaAntes, horaAntes, fechaNueva, horaNueva,
        event.servicioNombre(), event.profesionalNombre(), urlGestion);
    enviarSeguro(event.turnoId(), event.clienteTelefono(), event.clienteEmail(),
        "Turno reprogramado - " + event.nombreComercio(), mensajeCliente);

    // 2. Notificación al dueño del comercio (RF-10)
    String mensajeDueno = """
        Turno REPROGRAMADO en %s.
        Cliente: %s (%s)
        Servicio: %s
        Profesional: %s
        Antes: %s a las %s hs (liberado)
        Ahora: %s a las %s hs
        """.formatted(
        event.nombreComercio(), event.clienteNombre(), event.clienteTelefono(),
        event.servicioNombre(), event.profesionalNombre(),
        fechaAntes, horaAntes, fechaNueva, horaNueva);
    notificarComercio(event.turnoId(), event.comercioTelefono(), event.comercioEmail(),
        "Turno reprogramado - " + event.nombreComercio(), mensajeDueno);
  }

  private void notificarComercio(Long turnoId, String telefono, String email, String asunto, String mensaje) {
    if (telefono == null || telefono.isBlank()) {
      log.warn("Comercio sin telefonoNotificaciones configurado para turno {}. Se omite aviso al dueño.", turnoId);
      return;
    }
    enviarSeguro(turnoId, telefono, email, asunto, mensaje);
  }

  private void enviarSeguro(Long turnoId, String telefono, String email, String asunto, String mensaje) {
    try {
      notificacionService.enviarMensaje(telefono, email, asunto, mensaje);
    } catch (Exception ex) {
      log.error("Error enviando notificación para turno {}: {}", turnoId, ex.getMessage(), ex);
    }
  }
}