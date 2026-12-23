package com.gestion.turnos.services;

import com.gestion.turnos.dtos.publico.CrearReservaRequest;
import com.gestion.turnos.dtos.publico.ReservaPublicaResponse;
import com.gestion.turnos.events.TurnoConfirmadoEvent;
import com.gestion.turnos.exceptions.ResourceNotFoundException;
import com.gestion.turnos.models.*;
import com.gestion.turnos.models.enums.EstadoPago;
import com.gestion.turnos.models.enums.EstadoTurno;
import com.gestion.turnos.repositories.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Gestiona la creación y bloqueo temporal de reservas públicas (RF-06),
 * la generación de preferencias de pago en Mercado Pago (RF-07)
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
  private final TransaccionRepository transaccionRepository;
  private final MercadoPagoCheckoutService mercadoPagoCheckoutService;
  private final ApplicationEventPublisher eventPublisher;

  public ReservaPublicaService(
      ComercioRepository comercioRepository,
      ServicioRepository servicioRepository,
      ProfesionalRepository profesionalRepository,
      DisponibilidadHorariaRepository disponibilidadRepository,
      BloqueoExcepcionalRepository bloqueoRepository,
      TurnoRepository turnoRepository,
      ClienteRepository clienteRepository,
      TransaccionRepository transaccionRepository,
      MercadoPagoCheckoutService mercadoPagoCheckoutService,
      ApplicationEventPublisher eventPublisher) {
    this.comercioRepository = comercioRepository;
    this.servicioRepository = servicioRepository;
    this.profesionalRepository = profesionalRepository;
    this.disponibilidadRepository = disponibilidadRepository;
    this.bloqueoRepository = bloqueoRepository;
    this.turnoRepository = turnoRepository;
    this.clienteRepository = clienteRepository;
    this.transaccionRepository = transaccionRepository;
    this.mercadoPagoCheckoutService = mercadoPagoCheckoutService;
    this.eventPublisher = eventPublisher;
  }

  /**
   * Crea una reserva pública.
   * - Si montoSena > 0: crea el turno en PENDIENTE_PAGO, registra la Transaccion
   * en PENDIENTE, genera la Preference en Mercado Pago con external_reference =
   * turno.id y
   * devuelve initPoint.
   * - Si montoSena == 0: confirma el turno directamente (CONFIRMADO), publica el
   * evento
   * TurnoConfirmadoEvent y devuelve initPoint = null.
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

    boolean requiereSena = servicio.getMontoSena().compareTo(BigDecimal.ZERO) > 0;
    if (requiereSena && !comercio.tieneMercadoPagoConfigurado()) {
      throw new IllegalArgumentException(
          "Este comercio aún no habilitó su cuenta de Mercado Pago para recibir reservas con seña.");
    }

    LocalDate fecha = request.fecha();
    LocalTime horaInicio = request.horaInicio();
    LocalTime horaFin = horaInicio.plusMinutes(servicio.getDuracionMinutos());

    if (!horaFin.isAfter(horaInicio)) {
      throw new IllegalArgumentException("La duración del servicio excede el límite horario del día.");
    }
    if (fecha.equals(ahora.toLocalDate()) && horaInicio.isBefore(ahora.toLocalTime())) {
      throw new IllegalArgumentException("No se puede reservar un horario que ya pasó.");
    }

    // 2. Cargar disponibilidad semanal del día y bloqueos excepcionales
    int diaSemanaSrs = fecha.getDayOfWeek().getValue() % 7;
    List<DisponibilidadHoraria> franjasDelDia = disponibilidadRepository
        .findActivasByComercioAndDiaSemana(comercio.getId(), diaSemanaSrs);

    List<BloqueoExcepcional> bloqueosFecha = bloqueoRepository
        .findByComercioIdAndFecha(comercio.getId(), fecha);

    boolean comercioCerrado = bloqueosFecha.stream()
        .anyMatch(b -> b.getProfesional() == null && b.getHoraInicio() == null && b.getHoraFin() == null);
    if (comercioCerrado) {
      throw new IllegalArgumentException("El comercio permanece cerrado en la fecha seleccionada.");
    }

    List<Turno> turnosOcupadosDia = turnoRepository.findTurnosOcupadosEnFecha(comercio.getId(), fecha, ahora);

    // 3. Resolver el profesional candidato (puntual o "Me da igual" por menor
    // carga)
    Long profesionalSeleccionadoId = (request.profesionalId() != null)
        ? validarProfesionalPuntual(
            request.profesionalId(), franjasDelDia, bloqueosFecha, turnosOcupadosDia, horaInicio, horaFin)
        : seleccionarProfesionalMenorCarga(
            franjasDelDia, bloqueosFecha, turnosOcupadosDia, horaInicio, horaFin);

    // 4. Bloqueo pesimista en BD para prevenir overbooking concurrente (RN-03)
    Profesional profesionalBloqueado = profesionalRepository
        .findByIdAndComercioIdAndActivoTrueForUpdate(profesionalSeleccionadoId, comercio.getId())
        .orElseThrow(() -> new ResourceNotFoundException("El profesional seleccionado ya no está disponible."));

    boolean ocupadoEnUltimoInstante = turnoRepository.existeSolapamientoParaProfesional(
        profesionalBloqueado.getId(), fecha, horaInicio, horaFin, ahora);
    if (ocupadoEnUltimoInstante) {
      throw new IllegalArgumentException(
          "El horario seleccionado acaba de ser reservado por otro cliente. Por favor elige otro horario.");
    }

    // 5. Registrar o actualizar cliente
    Cliente cliente = obtenerOActualizarCliente(request);

    // 6. Persistir Turno según RN-01 y RN-02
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

    // 7. Si requiere seña > 0, registrar Transaccion PENDIENTE y generar Preference
    // en MP.
    // Si no requiere seña, el turno ya quedó CONFIRMADO y publicamos el evento
    // asíncrono.
    String initPoint = null;
    if (requiereSena) {
      Transaccion transaccion = Transaccion.builder()
          .turno(turno)
          .monto(servicio.getMontoSena())
          .estado(EstadoPago.PENDIENTE)
          .build();
      transaccionRepository.save(transaccion);

      initPoint = mercadoPagoCheckoutService.crearPreferenciaSena(turno);
    } else {
      eventPublisher.publishEvent(new TurnoConfirmadoEvent(
          turno.getId(),
          comercio.getNombreComercial(),
          comercio.getTelefonoNotificaciones(),
          comercio.getEmail(),
          cliente.getNombreCompleto(),
          cliente.getTelefonoWhatsapp(),
          cliente.getEmail(),
          servicio.getNombre(),
          profesionalBloqueado.getNombre(),
          turno.getFecha(),
          turno.getHoraInicio(),
          "Sin seña requerida ($0)",
          turno.getTokenGestion()));
    }

    return ReservaPublicaResponse.fromEntity(turno, initPoint);
  }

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

  private Long seleccionarProfesionalMenorCarga(
      List<DisponibilidadHoraria> franjasDelDia,
      List<BloqueoExcepcional> bloqueosFecha,
      List<Turno> turnosOcupadosDia,
      LocalTime horaInicio,
      LocalTime horaFin) {
    Map<Long, List<DisponibilidadHoraria>> franjasPorProfesional = franjasDelDia.stream()
        .collect(Collectors.groupingBy(f -> f.getProfesional().getId()));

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
            .thenComparingLong(Map.Entry::getKey))
        .map(Map.Entry::getKey)
        .orElseThrow(() -> new IllegalArgumentException(
            "No hay profesionales disponibles para el horario seleccionado."));
  }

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
            return true;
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