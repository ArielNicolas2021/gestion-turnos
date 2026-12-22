package com.gestion.turnos.services;

import com.gestion.turnos.repositories.TurnoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Proceso programado encargado de cumplir la regla de negocio RN-02:
 * libera automáticamente los horarios bloqueados por reservas en estado
 * PENDIENTE_PAGO
 * cuando transcurren más de 15 minutos sin acreditarse la seña.
 */
@Service
public class ExpiracionTurnosScheduler {

  private static final Logger log = LoggerFactory.getLogger(ExpiracionTurnosScheduler.class);
  private static final int MINUTOS_TOLERANCIA_PAGO = 15;

  private final TurnoRepository turnoRepository;

  public ExpiracionTurnosScheduler(TurnoRepository turnoRepository) {
    this.turnoRepository = turnoRepository;
  }

  /**
   * Se ejecuta cada 60.000 ms (1 minuto).
   * Busca todos los turnos en PENDIENTE_PAGO con más de 15 minutos desde su
   * fechaCreacion
   * y los actualiza a EXPIRADO para que queden disponibles en la agenda pública.
   */
  @Scheduled(fixedRate = 60000)
  @Transactional
  public void liberarTurnosImpagosVencidos() {
    LocalDateTime ahora = LocalDateTime.now();
    LocalDateTime limiteCreacion = ahora.minusMinutes(MINUTOS_TOLERANCIA_PAGO);

    int cantidadExpirados = turnoRepository.expirarTurnosImpagosVencidos(limiteCreacion, ahora);

    if (cantidadExpirados > 0) {
      log.info(
          "RN-02 Scheduler: Se expiraron y liberaron {} turno(s) impagos creados antes de {}.",
          cantidadExpirados,
          limiteCreacion);
    }
  }
}