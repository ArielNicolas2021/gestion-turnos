package com.gestion.turnos.dtos.publico;

import com.gestion.turnos.models.TransaccionSena;
import com.gestion.turnos.models.Turno;
import com.gestion.turnos.models.enums.EstadoPago;
import com.gestion.turnos.models.enums.EstadoTurno;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * DTO de salida con el detalle completo del turno consultado mediante su token
 * único (RF-08 / RF-09).
 * Informa al cliente si el turno puede cancelarse, el umbral horario del
 * comercio y si al cancelar
 * en este momento conserva su seña como saldo a favor (RN-04) o la pierde
 * (RN-05).
 */
public record DetalleTurnoPublicoResponse(
    Long turnoId,
    String tokenGestion,
    String comercioNombre,
    String comercioSlug,
    String servicioNombre,
    Integer duracionMinutos,
    BigDecimal precioTotal,
    BigDecimal montoSena,
    EstadoPago estadoPago,
    String profesionalNombre,
    String clienteNombre,
    LocalDate fecha,
    LocalTime horaInicio,
    LocalTime horaFin,
    EstadoTurno estadoTurno,
    Integer horasMinimasCancelacion,
    LocalDateTime limiteCancelacionSinPenalidad,
    boolean puedeCancelar,
    boolean conservaSenaSiCancelaAhora,
    boolean puedeReprogramar) {
  /**
   * Construye el detalle evaluando las reglas RN-04, RN-05 y RN-06 respecto a la
   * fecha/hora actual.
   */
  public static DetalleTurnoPublicoResponse fromEntity(
      Turno turno,
      TransaccionSena transaccion,
      LocalDateTime ahora) {
    LocalDateTime inicioTurno = LocalDateTime.of(turno.getFecha(), turno.getHoraInicio());
    int horasMinimas = turno.getComercio().getHorasMinimasCancelacion();
    LocalDateTime limiteSinPenalidad = inicioTurno.minusHours(horasMinimas);

    // Solo se pueden cancelar turnos futuros que estén CONFIRMADO o PENDIENTE_PAGO
    boolean esEstadoCancelable = turno.getEstado() == EstadoTurno.CONFIRMADO
        || turno.getEstado() == EstadoTurno.PENDIENTE_PAGO;
    boolean puedeCancelar = esEstadoCancelable && ahora.isBefore(inicioTurno);

    // RN-04: Si falta >= horasMinimas (ahora <= limiteSinPenalidad), conserva la
    // seña.
    // RN-05: Si falta < horasMinimas (ahora > limiteSinPenalidad), la seña queda
    // RETENIDA.
    boolean dentroDePlazo = !ahora.isAfter(limiteSinPenalidad);
    boolean conservaSena = puedeCancelar && dentroDePlazo;

    // RN-06: Solo puede reprogramar si está CONFIRMADO, dentro de plazo y nunca fue
    // reprogramado
    boolean puedeReprogramar = turno.getEstado() == EstadoTurno.CONFIRMADO
        && dentroDePlazo
        && !Boolean.TRUE.equals(turno.getReprogramado());

    EstadoPago estadoPagoActual = (transaccion != null) ? transaccion.getEstadoPago() : null;

    return new DetalleTurnoPublicoResponse(
        turno.getId(),
        turno.getTokenGestion(),
        turno.getComercio().getNombreComercial(),
        turno.getComercio().getSlugUrl(),
        turno.getServicio().getNombre(),
        turno.getServicio().getDuracionMinutos(),
        turno.getServicio().getPrecioTotal(),
        turno.getServicio().getMontoSena(),
        estadoPagoActual,
        turno.getProfesional().getNombre(),
        turno.getCliente().getNombreCompleto(),
        turno.getFecha(),
        turno.getHoraInicio(),
        turno.getHoraFin(),
        turno.getEstado(),
        horasMinimas,
        limiteSinPenalidad,
        puedeCancelar,
        conservaSena,
        puedeReprogramar);
  }
}