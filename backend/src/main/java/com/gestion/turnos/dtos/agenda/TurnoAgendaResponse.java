package com.gestion.turnos.dtos.agenda;

import com.gestion.turnos.models.Transaccion;
import com.gestion.turnos.models.Turno;
import com.gestion.turnos.models.enums.EstadoPago;
import com.gestion.turnos.models.enums.EstadoTurno;
import com.gestion.turnos.utils.WhatsAppLinkBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * DTO de salida para cada turno dentro del listado de la agenda diaria del
 * comercio (RF-12).
 * Incluye datos del cliente (con su historial de asistencias/ausencias),
 * profesional,
 * servicio y estado financiero de la seña.
 */
public record TurnoAgendaResponse(
    Long turnoId,
    LocalDate fecha,
    LocalTime horaInicio,
    LocalTime horaFin,
    EstadoTurno estado,
    Boolean reprogramado,
    Long profesionalId,
    String profesionalNombre,
    Long servicioId,
    String servicioNombre,
    Integer duracionMinutos,
    BigDecimal precioTotal,
    BigDecimal montoSena,
    EstadoPago estadoPago,
    Long clienteId,
    String clienteNombre,
    String clienteTelefono,
    Integer clienteAsistencias,
    Integer clienteAusencias,
    boolean recordatorioEnviado,
    String whatsappReenvioUrl) {
  public static TurnoAgendaResponse fromEntity(Turno turno, Transaccion transaccion, String frontendBaseUrl) {
    return new TurnoAgendaResponse(
        turno.getId(),
        turno.getFecha(),
        turno.getHoraInicio(),
        turno.getHoraFin(),
        turno.getEstado(),
        turno.getReprogramado(),
        turno.getProfesional().getId(),
        turno.getProfesional().getNombre(),
        turno.getServicio().getId(),
        turno.getServicio().getNombre(),
        turno.getServicio().getDuracionMinutos(),
        turno.getServicio().getPrecioTotal(),
        turno.getServicio().getMontoSena(),
        transaccion != null ? transaccion.getEstado() : null,
        turno.getCliente().getId(),
        turno.getCliente().getNombreCompleto(),
        turno.getCliente().getTelefonoWhatsapp(),
        turno.getCliente().getTotalAsistencias(),
        turno.getCliente().getTotalAusencias(),
        Boolean.TRUE.equals(turno.getRecordatorioEnviado()),
        WhatsAppLinkBuilder.construirLinkReenvio(turno, frontendBaseUrl));
  }
}