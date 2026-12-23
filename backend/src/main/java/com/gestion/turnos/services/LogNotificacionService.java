package com.gestion.turnos.services;

import com.gestion.turnos.utils.TelefonoNormalizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "app.notificaciones.provider", havingValue = "log", matchIfMissing = true)
public class LogNotificacionService implements NotificacionService {

  private static final Logger log = LoggerFactory.getLogger(LogNotificacionService.class);

  @Override
  public void enviarMensaje(String telefonoDestino, String emailDestino, String asunto, String cuerpo) {
    String telefonoNormalizado = TelefonoNormalizer.normalizarArgentina(telefonoDestino);
    log.info("[NOTIFICACION-LOCAL] Para WhatsApp={} | Email={} | Asunto='{}' | Mensaje=\n{}",
        telefonoNormalizado, emailDestino, asunto, cuerpo);
  }
}