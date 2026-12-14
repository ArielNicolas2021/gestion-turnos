package com.gestion.turnos.services;

import com.gestion.turnos.dtos.publico.CrearReservaRequest;
import com.gestion.turnos.dtos.publico.ReservaPublicaResponse;
import com.gestion.turnos.exceptions.ResourceNotFoundException;
import com.gestion.turnos.models.*;
import com.gestion.turnos.models.enums.EstadoPago;
import com.gestion.turnos.models.enums.EstadoTurno;
import com.gestion.turnos.repositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Gestiona la creación y bloqueo temporal de reservas públicas (RF-06),
 * la asignación balanceada de profesionales en modo "Me da igual"
 * y el control de concurrencia contra overbooking (RN-03).
 */
@Service
public class ReservaPublicaService {

  private static final int MINUTOS_BLOQUEO_PAGO = 15; // RN-02

  private final ComercioRepository comercioRepository;
  private final ServicioRepository servicioRepository;
  private final ProfesionalRepository profesionalRepository;
  private final DisponibilidadHorariaRepository disponibilidadRepository;
  private final BloqueoExcepcionalRepository bloqueoRepository;
  private final TurnoRepository turnoRepository;
  private final ClienteRepository clienteRepository;
  private final TransaccionSenaRepository transaccionSenaRepository;

  public ReservaPublicaService(
      ComercioRepository comercioRepository,
      ServicioRepository servicioRepository,
      ProfesionalRepository profesionalRepository,
      DisponibilidadHorariaRepository disponibilidadRepository,
      BloqueoExcepcionalRepository bloqueoRepository,
      TurnoRepository turnoRepository,
      ClienteRepository clienteRepository,
      TransaccionSenaRepository transaccionSenaRepository) {
    this.comercioRepository = comercioRepository;
    this.servicioRepository = servicioRepository;
    this.profesionalRepository = profesionalRepository;
    this.disponibilidadRepository = disponibilidadRepository;
    this.bloqueoRepository = bloqueoRepository;
    this.turnoRepository = turnoRepository;
    this.clienteRepository = clienteRepository;
    this.transaccionSenaRepository = transaccionSenaRepository;
  }

  /**
   * Crea un turno de forma transaccional y concurrentemente segura.
   * Si profesionalId es null, selecciona al profesional disponible con menor
   * carga
   * horaria acumulada en la fecha elegida.
   */
  @Transactional
  public ReservaPublicaResponse crearReserva(String slug, CrearReservaRequest request) {
    LocalDateTime ahora = LocalDateTime.now();

    // 1. Validar comercio y servicio activo
    Comercio comercio = comercioRepository.findBySlugUrl(slug)
        .orElseThrow(() -> new ResourceNotFoundException("Comercio no encontrado."));

    Servicio servicio = servicioRepository.findByIdAndComercioIdAndActivoTrue(
        request.servicioId(), comercio.getId())
        .orElseThrow(() -> new ResourceNotFoundException("Servicio no disponible en este comercio."));

    LocalDate fecha = request.fecha();
    LocalTime horaInicio = request.horaInicio();
    LocalTime horaFin = horaInicio.plusMinutes(servicio.getDuracionMinutos());

    // Validar que el horario no esté en el pasado ni desborde el día
    if (!horaFin.isAfter(horaInicio)) {
      throw new IllegalArgumentException("La duración del servicio excede el límite horario del día.");
    }
    if (fecha.equals(ahora.toLocalDate()) && horaInicio.isBefore(ahora.toLocalTime())) {
      throw new IllegalArgumentException("No se puede reservar un horario que ya pasó.");
    }

    // 2. Cargar disponibilidad semanal del día y bloqueos excepcionales de la fecha
    int diaSemanaSrs = fecha.getDayOfWeek().getValue() % 7;
    List<DisponibilidadHoraria> franjasDelDia = disponibilidadRepository
        .findActivasByComercioAndDiaSemana(comercio.getId(), diaSemanaSrs);

    List<BloqueoExcepcional> bloqueosFecha = bloqueoRepository
        .findByComercioIdAndFecha(comercio.getId(), fecha);

    // Verificar cierre total del comercio (ej. feriado)
    boolean comercioCerrado = bloqueosFecha.stream()
        .anyMatch(b -> b.getProfesional() == null && b.getHoraInicio() == null && b.getHoraFin() == null);
    if (comercioCerrado) {
      throw new IllegalArgumentException("El comercio permanece cerrado en la fecha seleccionada.");
    }

    List<Turno> turnosOcupadosDia = turnoRepository.findTurnosOcupadosEnFecha(comercio.getId(), fecha, ahora);

    // 3. Resolver el ID del profesional candidato (puntual o "Me da igual" con
    // menor carga)
    Long profesionalSeleccionadoId = (request.profesionalId() != null)
        ? validarProfesionalPuntual(
            request.profesionalId(), franjasDelDia, bloqueosFecha, turnosOcupadosDia, horaInicio, horaFin)
        : seleccionarProfesionalMenorCarga(
            franjasDelDia, bloqueosFecha, turnosOcupadosDia, horaInicio, horaFin);

    // 4. BLOQUEO PESIMISTA EN BASE DE DATOS (RN-03 - Prevención de Overbooking)
    // Serializa peticiones concurrentes sobre el mismo profesional antes de
    // insertar
    Profesional profesionalBloqueado = profesionalRepository
        .findByIdAndComercioIdAndActivoTrueForUpdate(profesionalSeleccionadoId, comercio.getId())
        .orElseThrow(() -> new ResourceNotFoundException("El profesional seleccionado ya no está disponible."));

    // Re-verificación crítica dentro del lock por si otro hilo reservó justo antes
    boolean ocupadoEnUltimoInstante = turnoRepository.existeSolapamientoParaProfesional(
        profesionalBloqueado.getId(), fecha, horaInicio, horaFin, ahora);
    if (ocupadoEnUltimoInstante) {
      throw new IllegalArgumentException(
          "El horario seleccionado acaba de ser reservado por otro cliente. Por favor elige otro horario.");
    }

    // 5. Registrar o actualizar datos del cliente por su WhatsApp
    Cliente cliente = obtenerOActualizarCliente(request);

    // 6. Aplicar RN-01 y RN-02: si hay seña > $0 queda PENDIENTE_PAGO por 15 min;
    // si es $0 queda CONFIRMADO
    boolean requiereSena = servicio.getMontoSena().compareTo(BigDecimal.ZERO) > 0;
    EstadoTurno estadoInicial = requiereSena ? EstadoTurno.PENDIENTE_PAGO : EstadoTurno.CONFIRMADO;
    LocalDateTime expiraEn = requiereSena ? ahora.plusMinutes(MINUTOS_BLOQUEO_PAGO) : null;

    Turno turno = Turno.builder()
        .comercio(comercio)
        .profesional(profesionalBloqueado)
        .servicio(servicio)
        .cliente(cliente)
        .fecha(fecha)
        .horaInicio(horaInicio)
        .horaFin(horaFin)
        .estado(estadoInicial)
        .expiraEn(expiraEn)
        .reprogramado(false)
        .recordatorioEnviado(false)
        .build();

    turno = turnoRepository.save(turno);

    // Si el servicio requiere seña, dejamos asentada la transacción inicial en
    // estado PENDIENTE
    if (requiereSena) {
      TransaccionSena transaccion = TransaccionSena.builder()
          .turno(turno)
          .montoAbonado(servicio.getMontoSena())
          .estadoPago(EstadoPago.PENDIENTE)
          .build();
      transaccionSenaRepository.save(transaccion);
    }

    return ReservaPublicaResponse.fromEntity(turno);
  }

  /**
   * Valida que el profesional elegido explícitamente trabaje ese día, cubra el
   * rango horario
   * y no tenga bloqueos ni turnos superpuestos.
   */
  private Long validarProfesionalPuntual(
      Long profesionalId,
      List<DisponibilidadHoraria> franjasDelDia,
      List<BloqueoExcepcional> bloqueosFecha,
      List<Turno> turnosOcupadosDia,
      LocalTime horaInicio,
      LocalTime horaFin) {
    List<DisponibilidadHoraria> franjasProf = franjasDelDia.stream()
        .filter(f -> f.getProfesional().getId().equals(profesionalId))
        .toList();

    if (franjasProf.isEmpty()) {
      throw new IllegalArgumentException("El profesional seleccionado no atiende en la fecha elegida.");
    }

    if (!estaDisponibleEnBloque(profesionalId, franjasProf, bloqueosFecha, turnosOcupadosDia, horaInicio, horaFin)) {
      throw new IllegalArgumentException("El profesional seleccionado no tiene disponibilidad en ese horario.");
    }

    return profesionalId;
  }

  /**
   * Modo "Me da igual": filtra todos los profesionales libres en [horaInicio,
   * horaFin)
   * y elige el que tenga menor cantidad de minutos reservados en ese día para
   * balancear la agenda.
   */
  private Long seleccionarProfesionalMenorCarga(
      List<DisponibilidadHoraria> franjasDelDia,
      List<BloqueoExcepcional> bloqueosFecha,
      List<Turno> turnosOcupadosDia,
      LocalTime horaInicio,
      LocalTime horaFin) {
    Map<Long, List<DisponibilidadHoraria>> franjasPorProfesional = franjasDelDia.stream()
        .collect(Collectors.groupingBy(f -> f.getProfesional().getId()));

    // Precalcular los minutos totales ocupados por cada profesional en el día
    Map<Long, Long> minutosOcupadosPorProf = turnosOcupadosDia.stream()
        .collect(Collectors.groupingBy(
            t -> t.getProfesional().getId(),
            Collectors.summingLong(t -> Duration.between(t.getHoraInicio(), t.getHoraFin()).toMinutes())));

    return franjasPorProfesional.entrySet().stream()
        .filter(entry -> estaDisponibleEnBloque(
            entry.getKey(), entry.getValue(), bloqueosFecha, turnosOcupadosDia, horaInicio, horaFin))
        .min(Comparator
            .comparingLong(
                (Map.Entry<Long, List<DisponibilidadHoraria>> e) -> minutosOcupadosPorProf.getOrDefault(e.getKey(), 0L))
            .thenComparingLong(Map.Entry::getKey) // Desempate determinista por ID
        )
        .map(Map.Entry::getKey)
        .orElseThrow(() -> new IllegalArgumentException(
            "No hay profesionales disponibles para el horario seleccionado."));
  }

  /**
   * Comprueba tres condiciones para un profesional en [horaInicio, horaFin):
   * 1. El bloque entra completo dentro de alguna de sus franjas laborales del
   * día.
   * 2. No tiene bloqueos excepcionales (día completo o parcial) que pisen el
   * bloque.
   * 3. No tiene turnos ocupados que se superpongan con el bloque.
   */
  private boolean estaDisponibleEnBloque(
      Long profesionalId,
      List<DisponibilidadHoraria> franjasProf,
      List<BloqueoExcepcional> bloqueosFecha,
      List<Turno> turnosOcupadosDia,
      LocalTime horaInicio,
      LocalTime horaFin) {
    boolean dentroDeJornada = franjasProf.stream()
        .anyMatch(f -> !horaInicio.isBefore(f.getHoraInicio()) && !horaFin.isAfter(f.getHoraFin()));
    if (!dentroDeJornada) {
      return false;
    }

    boolean tieneBloqueo = bloqueosFecha.stream()
        .filter(b -> b.getProfesional() == null || b.getProfesional().getId().equals(profesionalId))
        .anyMatch(b -> {
          if (b.getHoraInicio() == null && b.getHoraFin() == null) {
            return true; // Bloqueo de día completo
          }
          return b.getHoraInicio() != null && b.getHoraFin() != null
              && horaInicio.isBefore(b.getHoraFin()) && horaFin.isAfter(b.getHoraInicio());
        });
    if (tieneBloqueo) {
      return false;
    }

    return turnosOcupadosDia.stream()
        .filter(t -> t.getProfesional().getId().equals(profesionalId))
        .noneMatch(t -> horaInicio.isBefore(t.getHoraFin()) && horaFin.isAfter(t.getHoraInicio()));
  }

  /**
   * Busca un cliente existente por su número de WhatsApp o crea uno nuevo.
   */
  private Cliente obtenerOActualizarCliente(CrearReservaRequest request) {
    String telefonoLimpio = request.telefonoWhatsapp().trim();
    String nombreLimpio = request.nombreCliente().trim();
    String emailLimpio = (request.emailCliente() != null && !request.emailCliente().isBlank())
        ? request.emailCliente().trim().toLowerCase()
        : null;

    return clienteRepository.findByTelefonoWhatsapp(telefonoLimpio)
        .map(existente -> {
          existente.setNombreCompleto(nombreLimpio);
          if (emailLimpio != null) {
            existente.setEmail(emailLimpio);
          }
          return clienteRepository.save(existente);
        })
        .orElseGet(() -> clienteRepository.save(
            Cliente.builder()
                .nombreCompleto(nombreLimpio)
                .telefonoWhatsapp(telefonoLimpio)
                .email(emailLimpio)
                .build()));
  }
}