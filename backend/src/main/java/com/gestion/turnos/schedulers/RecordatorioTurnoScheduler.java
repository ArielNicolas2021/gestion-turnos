package com.gestion.turnos.schedulers;

import com.gestion.turnos.models.Turno;
import com.gestion.turnos.repositories.TurnoRepository;
import com.gestion.turnos.services.NotificacionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class RecordatorioTurnoScheduler {

  private static final Logger log = LoggerFactory.getLogger(RecordatorioTurnoScheduler.class);
  private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
  private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

  private final TurnoRepository turnoRepository;
  private final NotificacionService notificacionService;
  private final String frontendBaseUrl;

  public RecordatorioTurnoScheduler(
      TurnoRepository turnoRepository,
      NotificacionService notificacionService,
      @Value("${app.urls.frontend-base:http://localhost:5173}") String frontendBaseUrl) {
    this.turnoRepository = turnoRepository;
    this.notificacionService = notificacionService;
    this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
  }

  // Se ejecuta cada 5 minutos (300000 ms)
  @Scheduled(fixedRate = 300000)
  @Transactional
  public void enviarRecordatorios24Hs() {
    LocalDateTime ahora = LocalDateTime.now();
    LocalDateTime limite = ahora.plusHours(24);

    List<Turno> candidatos = turnoRepository.findPendientesRecordatorio(
        ahora.toLocalDate(), limite.toLocalDate());

    int enviados = 0;
    for (Turno turno : candidatos) {
      LocalDateTime inicioTurno = LocalDateTime.of(turno.getFecha(), turno.getHoraInicio());

      // Solo turnos futuros que comiencen dentro de las próximas 24 horas
      if (!inicioTurno.isAfter(ahora) || inicioTurno.isAfter(limite)) {
        continue;
      }

      String urlGestion = frontendBaseUrl + "/turno/" + turno.getTokenGestion();
      String mensaje = """
          Hola %s! Te recordamos tu turno en %s dentro de las próximas 24 horas.
          Servicio: %s
          Profesional: %s
          Fecha y hora: %s a las %s hs
          Gestionar, reprogramar o cancelar: %s
          """.formatted(
          turno.getCliente().getNombreCompleto(),
          turno.getComercio().getNombreComercial(),
          turno.getServicio().getNombre(),
          turno.getProfesional().getNombre(),
          turno.getFecha().format(FORMATO_FECHA),
          turno.getHoraInicio().format(FORMATO_HORA),
          urlGestion);

      try {
        notificacionService.enviarMensaje(
            turno.getCliente().getTelefonoWhatsapp(),
            turno.getCliente().getEmail(),
            "Recordatorio de turno - " + turno.getComercio().getNombreComercial(),
            mensaje);
        turno.setRecordatorioEnviado(true);
        turnoRepository.save(turno);
        enviados++;
      } catch (Exception ex) {
        log.error("Error enviando recordatorio para turno {}: {}", turno.getId(), ex.getMessage(), ex);
      }
    }

    if (enviados > 0) {
      log.info("[RECORDATORIOS-24H] Se enviaron {} recordatorio(s) correctamente.", enviados);
    }
  }
}