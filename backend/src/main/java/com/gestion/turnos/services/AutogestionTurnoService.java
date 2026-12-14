package com.gestion.turnos.services;

import com.gestion.turnos.dtos.publico.CancelacionTurnoResponse;
import com.gestion.turnos.dtos.publico.DetalleTurnoPublicoResponse;
import com.gestion.turnos.exceptions.ResourceNotFoundException;
import com.gestion.turnos.models.TransaccionSena;
import com.gestion.turnos.models.Turno;
import com.gestion.turnos.models.enums.EstadoPago;
import com.gestion.turnos.models.enums.EstadoTurno;
import com.gestion.turnos.repositories.TransaccionSenaRepository;
import com.gestion.turnos.repositories.TurnoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Servicio encargado de la autogestión pública de reservas mediante token único
 * (RF-08, RF-09).
 * Aplica las reglas financieras de cancelación dentro o fuera de ventana
 * horaria (RN-04 y RN-05).
 */
@Service
public class AutogestionTurnoService {

  private final TurnoRepository turnoRepository;
  private final TransaccionSenaRepository transaccionSenaRepository;

  public AutogestionTurnoService(
      TurnoRepository turnoRepository,
      TransaccionSenaRepository transaccionSenaRepository) {
    this.turnoRepository = turnoRepository;
    this.transaccionSenaRepository = transaccionSenaRepository;
  }

  /**
   * Obtiene el detalle actualizado de un turno a partir de su token único.
   * Si el turno estaba PENDIENTE_PAGO y ya superó los 15 minutos (RN-02),
   * actualiza
   * su estado a EXPIRADO en el momento para reflejar la realidad al cliente.
   */
  @Transactional
  public DetalleTurnoPublicoResponse obtenerDetallePorToken(String tokenGestion) {
    LocalDateTime ahora = LocalDateTime.now();

    Turno turno = turnoRepository.findDetalleByTokenGestion(tokenGestion)
        .orElseThrow(() -> new ResourceNotFoundException("El enlace de gestión no es válido o el turno no existe."));

    // Sincronización perezosa de expiración (RN-02) al consultar el enlace
    if (turno.getEstado() == EstadoTurno.PENDIENTE_PAGO
        && turno.getExpiraEn() != null
        && !ahora.isBefore(turno.getExpiraEn())) {
      turno.setEstado(EstadoTurno.EXPIRADO);
      turno = turnoRepository.save(turno);
    }

    TransaccionSena transaccion = transaccionSenaRepository.findByTurnoId(turno.getId())
        .orElse(null);

    return DetalleTurnoPublicoResponse.fromEntity(turno, transaccion, ahora);
  }

  /**
   * Cancela el turno identificado por su token único, libera el slot en la agenda
   * y resuelve el destino de la seña según la anticipación configurada por el
   * comercio:
   * - Anticipación >= horasMinimasCancelacion -> Seña queda
   * APLICADO_A_REPROGRAMACION (RN-04)
   * - Anticipación < horasMinimasCancelacion -> Seña queda RETENIDO (RN-05)
   */
  @Transactional
  public CancelacionTurnoResponse cancelarTurnoPorToken(String tokenGestion) {
    LocalDateTime ahora = LocalDateTime.now();

    Turno turno = turnoRepository.findDetalleByTokenGestion(tokenGestion)
        .orElseThrow(() -> new ResourceNotFoundException("El enlace de gestión no es válido o el turno no existe."));

    // 1. Validar que el turno pueda ser cancelado
    if (turno.getEstado() == EstadoTurno.CANCELADO) {
      throw new IllegalArgumentException("Este turno ya fue cancelado previamente.");
    }
    if (turno.getEstado() == EstadoTurno.COMPLETADO || turno.getEstado() == EstadoTurno.AUSENTE) {
      throw new IllegalArgumentException("No se puede cancelar un turno que ya fue finalizado.");
    }
    if (turno.getEstado() == EstadoTurno.EXPIRADO) {
      throw new IllegalArgumentException("La reserva expiró por falta de pago y el horario ya fue liberado.");
    }

    LocalDateTime inicioTurno = LocalDateTime.of(turno.getFecha(), turno.getHoraInicio());
    if (!ahora.isBefore(inicioTurno)) {
      throw new IllegalArgumentException("No es posible cancelar un turno cuya hora de inicio ya comenzó o pasó.");
    }

    // 2. Evaluar ventana horaria configurada por el comercio (ej. 24 horas)
    int horasMinimas = turno.getComercio().getHorasMinimasCancelacion();
    LocalDateTime limiteSinPenalidad = inicioTurno.minusHours(horasMinimas);
    boolean dentroDeTermino = !ahora.isAfter(limiteSinPenalidad);

    // 3. Liberar el slot inmediatamente cambiando el estado del turno a CANCELADO
    EstadoTurno estadoPrevio = turno.getEstado();
    turno.setEstado(EstadoTurno.CANCELADO);
    turno.setExpiraEn(null);
    turnoRepository.save(turno);

    // 4. Resolver destino financiero de la seña si corresponde (RN-04 vs RN-05)
    TransaccionSena transaccion = transaccionSenaRepository.findByTurnoId(turno.getId())
        .orElse(null);

    EstadoPago nuevoEstadoPago = null;
    boolean senaConservada = false;
    String mensaje;

    if (transaccion != null && transaccion.getMontoAbonado().compareTo(BigDecimal.ZERO) > 0) {
      if (estadoPrevio == EstadoTurno.CONFIRMADO && transaccion.getEstadoPago() == EstadoPago.APROBADO) {
        if (dentroDeTermino) {
          // RN-04: Cancelación con anticipación suficiente -> saldo a favor
          transaccion.setEstadoPago(EstadoPago.APLICADO_A_REPROGRAMACION);
          senaConservada = true;
          mensaje = "Turno cancelado dentro del plazo permitido (" + horasMinimas
              + " hs de anticipación). Tu seña de $" + transaccion.getMontoAbonado()
              + " queda conservada como saldo a favor.";
        } else {
          // RN-05: Cancelación tardía -> seña retenida por el comercio
          transaccion.setEstadoPago(EstadoPago.RETENIDO);
          senaConservada = false;
          mensaje = "Turno cancelado fuera del plazo de " + horasMinimas
              + " hs de anticipación. El horario fue liberado y la seña de $"
              + transaccion.getMontoAbonado() + " quedó retenida por el comercio.";
        }
        transaccionSenaRepository.save(transaccion);
        nuevoEstadoPago = transaccion.getEstadoPago();
      } else {
        // El turno estaba PENDIENTE_PAGO (nunca se acreditó el pago)
        nuevoEstadoPago = transaccion.getEstadoPago();
        mensaje = "Reserva pendiente de pago cancelada. El horario quedó liberado.";
      }
    } else {
      // Servicio sin seña ($0)
      mensaje = "Turno cancelado correctamente. El horario quedó liberado.";
    }

    return new CancelacionTurnoResponse(
        turno.getId(),
        turno.getTokenGestion(),
        turno.getFecha(),
        turno.getHoraInicio(),
        turno.getEstado(),
        true,
        turno.getServicio().getMontoSena(),
        nuevoEstadoPago,
        senaConservada,
        mensaje);
  }
}