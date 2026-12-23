package com.gestion.turnos.services;

import com.gestion.turnos.dtos.publico.*;
import com.gestion.turnos.events.TurnoCanceladoEvent;
import com.gestion.turnos.events.TurnoReprogramadoEvent;
import com.gestion.turnos.exceptions.ResourceNotFoundException;
import com.gestion.turnos.models.*;
import com.gestion.turnos.models.enums.EstadoPago;
import com.gestion.turnos.models.enums.EstadoTurno;
import com.gestion.turnos.repositories.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Servicio encargado de la autogestión pública de reservas mediante token único
 * (RF-08, RF-09):
 * - Consulta de detalle y evaluación de penalidad.
 * - Cancelación con retención o saldo a favor (RN-04, RN-05).
 * - Reprogramación única con traslado de seña dentro de ventana horaria
 * (RN-06).
 */
@Service
public class AutogestionTurnoService {

  private final TurnoRepository turnoRepository;
  private final TransaccionRepository transaccionRepository;
  private final ProfesionalRepository profesionalRepository;
  private final DisponibilidadHorariaRepository disponibilidadRepository;
  private final BloqueoExcepcionalRepository bloqueoRepository;
  private final ApplicationEventPublisher eventPublisher;

  public AutogestionTurnoService(
      TurnoRepository turnoRepository,
      TransaccionRepository transaccionRepository,
      ProfesionalRepository profesionalRepository,
      DisponibilidadHorariaRepository disponibilidadRepository,
      BloqueoExcepcionalRepository bloqueoRepository,
      ApplicationEventPublisher eventPublisher) {
    this.turnoRepository = turnoRepository;
    this.transaccionRepository = transaccionRepository;
    this.profesionalRepository = profesionalRepository;
    this.disponibilidadRepository = disponibilidadRepository;
    this.bloqueoRepository = bloqueoRepository;
    this.eventPublisher = eventPublisher;
  }

  @Transactional
  public DetalleTurnoPublicoResponse obtenerDetallePorToken(String tokenGestion) {
    LocalDateTime ahora = LocalDateTime.now();

    Turno turno = turnoRepository.findDetalleByTokenGestion(tokenGestion)
        .orElseThrow(() -> new ResourceNotFoundException("El enlace de gestión no es válido o el turno no existe."));

    if (turno.getEstado() == EstadoTurno.PENDIENTE_PAGO
        && turno.getExpiraEn() != null
        && !ahora.isBefore(turno.getExpiraEn())) {
      turno.setEstado(EstadoTurno.EXPIRADO);
      turno = turnoRepository.save(turno);
    }

    Transaccion transaccion = transaccionRepository.findByTurnoId(turno.getId()).orElse(null);
    return DetalleTurnoPublicoResponse.fromEntity(turno, transaccion, ahora);
  }

  @Transactional
  public CancelacionTurnoResponse cancelarTurnoPorToken(String tokenGestion) {
    LocalDateTime ahora = LocalDateTime.now();

    Turno turno = turnoRepository.findDetalleByTokenGestion(tokenGestion)
        .orElseThrow(() -> new ResourceNotFoundException("El enlace de gestión no es válido o el turno no existe."));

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

    int horasMinimas = turno.getComercio().getHorasMinimasCancelacion();
    LocalDateTime limiteSinPenalidad = inicioTurno.minusHours(horasMinimas);
    boolean dentroDeTermino = !ahora.isAfter(limiteSinPenalidad);

    EstadoTurno estadoPrevio = turno.getEstado();
    turno.setEstado(EstadoTurno.CANCELADO);
    turno.setExpiraEn(null);
    turnoRepository.save(turno);

    Transaccion transaccion = transaccionRepository.findByTurnoId(turno.getId()).orElse(null);

    EstadoPago nuevoEstadoPago = null;
    boolean senaConservada = false;
    String mensaje;
    String detalleSenaDueno;

    if (transaccion != null && transaccion.getMonto().compareTo(BigDecimal.ZERO) > 0) {
      if (estadoPrevio == EstadoTurno.CONFIRMADO && transaccion.getEstado() == EstadoPago.APROBADO) {
        if (dentroDeTermino) {
          transaccion.setEstado(EstadoPago.APLICADO_A_REPROGRAMACION);
          senaConservada = true;
          mensaje = "Turno cancelado dentro del plazo permitido (" + horasMinimas
              + " hs de anticipación). Tu seña de $" + transaccion.getMonto()
              + " queda conservada como saldo a favor.";
          detalleSenaDueno = "Cancelación dentro de término (saldo a favor del cliente: $"
              + transaccion.getMonto() + ").";
        } else {
          transaccion.setEstado(EstadoPago.RETENIDO);
          senaConservada = false;
          mensaje = "Turno cancelado fuera del plazo de " + horasMinimas
              + " hs de anticipación. El horario fue liberado y la seña de $"
              + transaccion.getMonto() + " quedó retenida por el comercio.";
          detalleSenaDueno = "Cancelación fuera de término (⚠️ Seña retenida a favor del local: $"
              + transaccion.getMonto() + ").";
        }
        transaccionRepository.save(transaccion);
        nuevoEstadoPago = transaccion.getEstado();
      } else {
        nuevoEstadoPago = transaccion.getEstado();
        mensaje = "Reserva pendiente de pago cancelada. El horario quedó liberado.";
        detalleSenaDueno = "Reserva pendiente de pago cancelada (sin seña abonada).";
      }
    } else {
      mensaje = "Turno cancelado correctamente. El horario quedó liberado.";
      detalleSenaDueno = "Turno sin seña requerida.";
    }

    eventPublisher.publishEvent(new TurnoCanceladoEvent(
        turno.getId(),
        turno.getComercio().getNombreComercial(),
        turno.getComercio().getTelefonoNotificaciones(),
        turno.getComercio().getEmail(),
        turno.getCliente().getNombreCompleto(),
        turno.getCliente().getTelefonoWhatsapp(),
        turno.getCliente().getEmail(),
        turno.getServicio().getNombre(),
        turno.getProfesional().getNombre(),
        turno.getFecha(),
        turno.getHoraInicio(),
        mensaje,
        detalleSenaDueno));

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

  /**
   * Reprograma un turno CONFIRMADO hacia una nueva fecha/hora/profesional (RN-04,
   * RN-06):
   * 1. Valida estado CONFIRMADO.
   * 2. Valida que reprogramado == false (máximo 1 reprogramación por reserva).
   * 3. Valida anticipación >= horasMinimasCancelacion respecto al turno original.
   * 4. Verifica disponibilidad real del nuevo slot y adquiere lock pesimista
   * anti-overbooking.
   * 5. Actualiza fecha/hora/profesional, marca reprogramado = true y actualiza la
   * Transaccion
   * a APLICADO_A_REPROGRAMACION (si tenía seña abonada).
   */
  @Transactional
  public ReprogramacionTurnoResponse reprogramarTurnoPorToken(
      String tokenGestion,
      ReprogramarTurnoRequest request) {
    LocalDateTime ahora = LocalDateTime.now();

    // 1. Buscar turno por token único
    Turno turno = turnoRepository.findDetalleByTokenGestion(tokenGestion)
        .orElseThrow(() -> new ResourceNotFoundException("El enlace de gestión no es válido o el turno no existe."));

    // 2. Validar estado CONFIRMADO
    if (turno.getEstado() != EstadoTurno.CONFIRMADO) {
      throw new IllegalArgumentException(
          "Solo se pueden reprogramar turnos en estado CONFIRMADO (estado actual: " + turno.getEstado() + ").");
    }

    // 3. Validar límite de 1 reprogramación por reserva (RN-06)
    if (Boolean.TRUE.equals(turno.getReprogramado())) {
      throw new IllegalArgumentException(
          "Este turno ya fue reprogramado una vez y no admite nuevos cambios.");
    }

    // 4. Validar anticipación mínima configurada por el comercio respecto a la cita
    // original
    LocalDateTime inicioOriginal = LocalDateTime.of(turno.getFecha(), turno.getHoraInicio());
    int horasMinimas = turno.getComercio().getHorasMinimasCancelacion();
    LocalDateTime limiteReprogramacion = inicioOriginal.minusHours(horasMinimas);

    if (ahora.isAfter(limiteReprogramacion)) {
      throw new IllegalArgumentException(
          "El plazo para reprogramar sin perder la seña venció (se requieren al menos "
              + horasMinimas + " hs de anticipación).");
    }

    // 5. Validar que el nuevo horario solicitado sea futuro y coherente
    LocalDate nuevaFecha = request.nuevaFecha();
    LocalTime nuevaHoraInicio = request.nuevaHoraInicio();
    int duracionMinutos = turno.getServicio().getDuracionMinutos();
    LocalTime nuevaHoraFin = nuevaHoraInicio.plusMinutes(duracionMinutos);

    if (!nuevaHoraFin.isAfter(nuevaHoraInicio)) {
      throw new IllegalArgumentException("La duración del servicio excede el límite horario del día.");
    }
    if (nuevaFecha.equals(ahora.toLocalDate()) && nuevaHoraInicio.isBefore(ahora.toLocalTime())) {
      throw new IllegalArgumentException("El nuevo horario elegido ya pasó.");
    }

    // Evitar reprogramación idéntica al mismo día, hora y profesional
    Long profesionalDestinoId = (request.nuevoProfesionalId() != null)
        ? request.nuevoProfesionalId()
        : turno.getProfesional().getId();

    if (nuevaFecha.equals(turno.getFecha())
        && nuevaHoraInicio.equals(turno.getHoraInicio())
        && profesionalDestinoId.equals(turno.getProfesional().getId())) {
      throw new IllegalArgumentException("El nuevo horario y profesional coinciden con tu turno actual.");
    }

    // 6. Adquirir bloqueo pesimista sobre el profesional destino (RN-03)
    Long comercioId = turno.getComercio().getId();
    Profesional profesionalDestino = profesionalRepository
        .findByIdAndComercioIdAndActivoTrueForUpdate(profesionalDestinoId, comercioId)
        .orElseThrow(() -> new ResourceNotFoundException("El profesional seleccionado no está disponible."));

    // 7. Verificar jornada laboral, bloqueos excepcionales y disponibilidad libre
    // del nuevo slot
    validarDisponibilidadNuevoSlot(
        comercioId,
        profesionalDestino.getId(),
        turno.getId(),
        nuevaFecha,
        nuevaHoraInicio,
        nuevaHoraFin,
        ahora);

    // Guardamos datos anteriores para informar claramente en la respuesta y el
    // evento
    LocalDate fechaAnterior = turno.getFecha();
    LocalTime horaInicioAnterior = turno.getHoraInicio();

    // 8. Actualizar Turno y marcar reprogramado = true
    turno.setProfesional(profesionalDestino);
    turno.setFecha(nuevaFecha);
    turno.setHoraInicio(nuevaHoraInicio);
    turno.setHoraFin(nuevaHoraFin);
    turno.setReprogramado(true);
    turno.setRecordatorioEnviado(false); // Permitir nuevo recordatorio para la nueva fecha (RF-11)
    turnoRepository.save(turno);

    // 9. Trasladar la seña abonada marcando la Transaccion como
    // APLICADO_A_REPROGRAMACION (RN-04 / RN-06)
    Transaccion transaccion = transaccionRepository.findByTurnoId(turno.getId()).orElse(null);
    EstadoPago estadoSenaFinal = null;
    String mensaje;

    if (transaccion != null && transaccion.getMonto().compareTo(BigDecimal.ZERO) > 0) {
      if (transaccion.getEstado() == EstadoPago.APROBADO) {
        transaccion.setEstado(EstadoPago.APLICADO_A_REPROGRAMACION);
        transaccionRepository.save(transaccion);
      }
      estadoSenaFinal = transaccion.getEstado();
      mensaje = "Turno reprogramado con éxito para el " + nuevaFecha + " a las " + nuevaHoraInicio
          + ". Tu seña de $" + transaccion.getMonto() + " fue trasladada automáticamente a la nueva cita.";
    } else {
      mensaje = "Turno reprogramado con éxito para el " + nuevaFecha + " a las " + nuevaHoraInicio + ".";
    }

    eventPublisher.publishEvent(new TurnoReprogramadoEvent(
        turno.getId(),
        turno.getComercio().getNombreComercial(),
        turno.getComercio().getTelefonoNotificaciones(),
        turno.getComercio().getEmail(),
        turno.getCliente().getNombreCompleto(),
        turno.getCliente().getTelefonoWhatsapp(),
        turno.getCliente().getEmail(),
        turno.getServicio().getNombre(),
        profesionalDestino.getNombre(),
        fechaAnterior,
        horaInicioAnterior,
        nuevaFecha,
        nuevaHoraInicio,
        turno.getTokenGestion()));

    return new ReprogramacionTurnoResponse(
        turno.getId(),
        turno.getTokenGestion(),
        turno.getServicio().getNombre(),
        profesionalDestino.getId(),
        profesionalDestino.getNombre(),
        fechaAnterior,
        horaInicioAnterior,
        nuevaFecha,
        nuevaHoraInicio,
        nuevaHoraFin,
        turno.getEstado(),
        true,
        turno.getServicio().getMontoSena(),
        estadoSenaFinal,
        mensaje);
  }

  /**
   * Valida que el profesional destino atienda en la nueva fecha/hora, no tenga
   * bloqueos
   * excepcionales y no posea otro turno ocupado solapado.
   */
  private void validarDisponibilidadNuevoSlot(
      Long comercioId,
      Long profesionalId,
      Long turnoIdExcluido,
      LocalDate fecha,
      LocalTime horaInicio,
      LocalTime horaFin,
      LocalDateTime ahora) {
    int diaSemanaSrs = fecha.getDayOfWeek().getValue() % 7;

    boolean dentroDeJornada = disponibilidadRepository
        .findActivasByComercioAndDiaSemana(comercioId, diaSemanaSrs)
        .stream()
        .filter(d -> d.getProfesional().getId().equals(profesionalId))
        .anyMatch(d -> !horaInicio.isBefore(d.getHoraInicio()) && !horaFin.isAfter(d.getHoraFin()));

    if (!dentroDeJornada) {
      throw new IllegalArgumentException(
          "El profesional seleccionado no atiende en la fecha u horario elegido.");
    }

    List<BloqueoExcepcional> bloqueos = bloqueoRepository.findByComercioIdAndFecha(comercioId, fecha);
    boolean tieneBloqueo = bloqueos.stream()
        .filter(b -> b.getProfesional() == null || b.getProfesional().getId().equals(profesionalId))
        .anyMatch(b -> {
          if (b.getHoraInicio() == null && b.getHoraFin() == null) {
            return true;
          }
          return b.getHoraInicio() != null && b.getHoraFin() != null
              && horaInicio.isBefore(b.getHoraFin()) && horaFin.isAfter(b.getHoraInicio());
        });

    if (tieneBloqueo) {
      throw new IllegalArgumentException(
          "Existen bloqueos o feriados en la fecha u horario seleccionado.");
    }

    boolean ocupado = turnoRepository.existeSolapamientoExcluyendoTurno(
        profesionalId, turnoIdExcluido, fecha, horaInicio, horaFin, ahora);

    if (ocupado) {
      throw new IllegalArgumentException(
          "El nuevo horario seleccionado ya no se encuentra disponible.");
    }
  }
}