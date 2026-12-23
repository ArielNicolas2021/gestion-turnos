package com.gestion.turnos.dtos.agenda;

import com.gestion.turnos.models.Transaccion;
import com.gestion.turnos.models.Turno;
import com.gestion.turnos.models.enums.EstadoPago;
import com.gestion.turnos.models.enums.EstadoTurno;
import com.gestion.turnos.utils.WhatsAppLinkBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * DTO detallado de un turno específico para inspección en el panel
 * administrativo.
 * Expone información completa del cliente, servicio, profesional y auditoría de
 * seña.
 */
public record DetalleTurnoAdminResponse(
    Long turnoId,
    LocalDate fecha,
    LocalTime horaInicio,
    LocalTime horaFin,
    EstadoTurno estadoTurno,
    Boolean reprogramado,
    LocalDateTime expiraEn,
    LocalDateTime fechaCreacion,
    String tokenGestion,
    Long profesionalId,
    String profesionalNombre,
    String profesionalEspecialidad,
    Long servicioId,
    String servicioNombre,
    String servicioDescripcion,
    Integer duracionMinutos,
    BigDecimal precioTotal,
    BigDecimal montoSena,
    EstadoPago estadoPago,
    String idExternoPasarela,
    LocalDateTime fechaPagoSena,
    Long clienteId,
    String clienteNombre,
    String clienteTelefono,
    String clienteEmail,
    Integer clienteAsistencias,
    Integer clienteAusencias,
    Boolean recordatorioEnviado,
    String whatsappReenvioUrl) {
  public static DetalleTurnoAdminResponse fromEntity(Turno turno, Transaccion transaccion, String frontendBaseUrl) {
    return new DetalleTurnoAdminResponse(
        turno.getId(),
        turno.getFecha(),
        turno.getHoraInicio(),
        turno.getHoraFin(),
        turno.getEstado(),
        turno.getReprogramado(),
        turno.getExpiraEn(),
        turno.getFechaCreacion(),
        turno.getTokenGestion(),
        turno.getProfesional().getId(),
        turno.getProfesional().getNombre(),
        turno.getProfesional().getEspecialidad(),
        turno.getServicio().getId(),
        turno.getServicio().getNombre(),
        turno.getServicio().getDescripcionBreve(),
        turno.getServicio().getDuracionMinutos(),
        turno.getServicio().getPrecioTotal(),
        turno.getServicio().getMontoSena(),
        transaccion != null ? transaccion.getEstado() : null,
        transaccion != null ? transaccion.getExternalPaymentId() : null,
        transaccion != null ? transaccion.getFechaPago() : null,
        turno.getCliente().getId(),
        turno.getCliente().getNombreCompleto(),
        turno.getCliente().getTelefonoWhatsapp(),
        turno.getCliente().getEmail(),
        turno.getCliente().getTotalAsistencias(),
        turno.getCliente().getTotalAusencias(),
        Boolean.TRUE.equals(turno.getRecordatorioEnviado()),
        WhatsAppLinkBuilder.construirLinkReenvio(turno, frontendBaseUrl));
  }
}