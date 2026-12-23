package com.gestion.turnos.services;

import com.gestion.turnos.dtos.agenda.AgendaDiariaResumenResponse;
import com.gestion.turnos.dtos.agenda.DetalleTurnoAdminResponse;
import com.gestion.turnos.dtos.agenda.TurnoAgendaResponse;
import com.gestion.turnos.exceptions.ResourceNotFoundException;
import com.gestion.turnos.models.Cliente;
import com.gestion.turnos.models.Transaccion;
import com.gestion.turnos.models.Turno;
import com.gestion.turnos.models.enums.EstadoPago;
import com.gestion.turnos.models.enums.EstadoTurno;
import com.gestion.turnos.repositories.ClienteRepository;
import com.gestion.turnos.repositories.TransaccionRepository;
import com.gestion.turnos.repositories.TurnoRepository;
import com.gestion.turnos.security.TenantContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Servicio administrativo para gestionar la agenda diaria del comercio (RF-12):
 * - Consulta turnos del día con filtro opcional por profesional y KPIs diarios.
 * - Consulta el detalle completo de un turno individual.
 * - Registra asistencia (COMPLETADO) o ausencia (AUSENTE / No-Show) aplicando
 * RN-07.
 */
@Service
public class AgendaAdminService {

  private final TurnoRepository turnoRepository;
  private final TransaccionRepository transaccionRepository;
  private final ClienteRepository clienteRepository;
  private final TenantContext tenantContext;
  private final String frontendBaseUrl;

  public AgendaAdminService(
      TurnoRepository turnoRepository,
      TransaccionRepository transaccionRepository,
      ClienteRepository clienteRepository,
      TenantContext tenantContext,
      @Value("${app.urls.frontend-base:http://localhost:5173}") String frontendBaseUrl) {
    this.turnoRepository = turnoRepository;
    this.transaccionRepository = transaccionRepository;
    this.clienteRepository = clienteRepository;
    this.tenantContext = tenantContext;
    this.frontendBaseUrl = frontendBaseUrl;
  }

  /**
   * Obtiene la agenda completa de una fecha para el comercio autenticado (aislado
   * por JWT),
   * calculando además los indicadores operativos y financieros de la jornada.
   */
  @Transactional(readOnly = true)
  public AgendaDiariaResumenResponse obtenerAgendaDiaria(LocalDate fecha, Long profesionalId) {
    Long comercioId = tenantContext.getCurrentComercioId();
    List<Turno> turnos = turnoRepository.findAgendaDiaria(comercioId, fecha, profesionalId);

    if (turnos.isEmpty()) {
      return new AgendaDiariaResumenResponse(
          fecha, profesionalId, 0, 0, 0, 0, 0, BigDecimal.ZERO, List.of());
    }

    // Recuperar todas las transacciones de señas en una sola consulta SQL
    List<Long> turnoIds = turnos.stream().map(Turno::getId).toList();
    Map<Long, Transaccion> transaccionesPorTurno = transaccionRepository
        .findByTurnoIdIn(turnoIds)
        .stream()
        .collect(Collectors.toMap(ts -> ts.getTurno().getId(), Function.identity()));

    List<TurnoAgendaResponse> turnosDto = turnos.stream()
        .map(t -> TurnoAgendaResponse.fromEntity(t, transaccionesPorTurno.get(t.getId()), frontendBaseUrl))
        .toList();

    // Calcular métricas rápidas de la jornada
    int confirmados = 0;
    int pendientesPago = 0;
    int completados = 0;
    int ausentes = 0;
    BigDecimal totalSenasIngresadas = BigDecimal.ZERO;

    for (TurnoAgendaResponse item : turnosDto) {
      switch (item.estado()) {
        case CONFIRMADO -> confirmados++;
        case PENDIENTE_PAGO -> pendientesPago++;
        case COMPLETADO -> completados++;
        case AUSENTE -> ausentes++;
        default -> {
          /* CANCELADO y EXPIRADO no suman como activos */ }
      }

      if (item.montoSena() != null
          && (item.estadoPago() == EstadoPago.APROBADO || item.estadoPago() == EstadoPago.RETENIDO)) {
        totalSenasIngresadas = totalSenasIngresadas.add(item.montoSena());
      }
    }

    int totalActivos = confirmados + pendientesPago + completados + ausentes;

    return new AgendaDiariaResumenResponse(
        fecha,
        profesionalId,
        totalActivos,
        confirmados,
        pendientesPago,
        completados,
        ausentes,
        totalSenasIngresadas,
        turnosDto);
  }

  /**
   * Obtiene el detalle completo de un turno puntual perteneciente al comercio
   * autenticado.
   */
  @Transactional(readOnly = true)
  public DetalleTurnoAdminResponse obtenerDetalleTurno(Long turnoId) {
    Long comercioId = tenantContext.getCurrentComercioId();

    Turno turno = turnoRepository.findByIdAndComercioIdWithDetails(turnoId, comercioId)
        .orElseThrow(() -> new ResourceNotFoundException("Turno no encontrado en este comercio."));

    Transaccion transaccion = transaccionRepository.findByTurnoId(turno.getId()).orElse(null);

    return DetalleTurnoAdminResponse.fromEntity(turno, transaccion, frontendBaseUrl);
  }

  /**
   * Marca un turno como COMPLETADO o AUSENTE (No-Show).
   * Incrementa el historial del cliente y consolida la seña si hubo ausencia
   * (RN-07).
   */
  @Transactional
  public TurnoAgendaResponse marcarAsistencia(Long turnoId, EstadoTurno nuevoEstado) {
    if (nuevoEstado != EstadoTurno.COMPLETADO && nuevoEstado != EstadoTurno.AUSENTE) {
      throw new IllegalArgumentException("Solo se permite marcar el turno como COMPLETADO o AUSENTE.");
    }

    Long comercioId = tenantContext.getCurrentComercioId();
    Turno turno = turnoRepository.findByIdAndComercioIdWithDetails(turnoId, comercioId)
        .orElseThrow(() -> new ResourceNotFoundException("Turno no encontrado en este comercio."));

    if (turno.getEstado() == EstadoTurno.CANCELADO || turno.getEstado() == EstadoTurno.EXPIRADO) {
      throw new IllegalArgumentException("No se puede registrar asistencia sobre un turno cancelado o expirado.");
    }
    if (turno.getEstado() == EstadoTurno.COMPLETADO || turno.getEstado() == EstadoTurno.AUSENTE) {
      throw new IllegalArgumentException("El turno ya fue cerrado previamente como " + turno.getEstado() + ".");
    }

    turno.setEstado(nuevoEstado);
    turno = turnoRepository.save(turno);

    // Actualizar historial de asistencias o ausencias del cliente (RF-12)
    Cliente cliente = turno.getCliente();
    if (nuevoEstado == EstadoTurno.COMPLETADO) {
      cliente.setTotalAsistencias(cliente.getTotalAsistencias() + 1);
    } else {
      cliente.setTotalAusencias(cliente.getTotalAusencias() + 1);
    }
    clienteRepository.save(cliente);

    // Si hubo ausencia sin aviso (No-Show) y había seña aprobada, queda consolidada
    // para el local (RN-07)
    Transaccion transaccion = transaccionRepository.findByTurnoId(turno.getId()).orElse(null);
    if (nuevoEstado == EstadoTurno.AUSENTE
        && transaccion != null
        && transaccion.getEstado() == EstadoPago.APROBADO) {
      transaccion.setEstado(EstadoPago.RETENIDO);
      transaccion = transaccionRepository.save(transaccion);
    }

    return TurnoAgendaResponse.fromEntity(turno, transaccion, frontendBaseUrl);
  }
}