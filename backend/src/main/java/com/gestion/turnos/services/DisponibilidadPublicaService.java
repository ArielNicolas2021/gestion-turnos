package com.gestion.turnos.services;

import com.gestion.turnos.dtos.publico.DisponibilidadPublicaResponse;
import com.gestion.turnos.dtos.publico.ProfesionalDisponibleResponse;
import com.gestion.turnos.dtos.publico.SlotDisponibleResponse;
import com.gestion.turnos.exceptions.ResourceNotFoundException;
import com.gestion.turnos.models.*;
import com.gestion.turnos.repositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Motor de cálculo dinámico de disponibilidad pública (RF-05).
 * Determina qué profesionales trabajan en una fecha y calcula los horarios
 * libres
 * reales donde entra la duración completa del servicio seleccionado.
 */
@Service
public class DisponibilidadPublicaService {

  /**
   * Granularidad (en minutos) con la que avanzan los inicios de turnos ofrecidos
   * al cliente
   * dentro de una ventana libre (ej. 09:00, 09:15, 09:30...).
   */
  private static final int PASO_GRILLA_MINUTOS = 15;

  private final ComercioRepository comercioRepository;
  private final ServicioRepository servicioRepository;
  private final DisponibilidadHorariaRepository disponibilidadRepository;
  private final BloqueoExcepcionalRepository bloqueoRepository;
  private final TurnoRepository turnoRepository;

  public DisponibilidadPublicaService(
      ComercioRepository comercioRepository,
      ServicioRepository servicioRepository,
      DisponibilidadHorariaRepository disponibilidadRepository,
      BloqueoExcepcionalRepository bloqueoRepository,
      TurnoRepository turnoRepository) {
    this.comercioRepository = comercioRepository;
    this.servicioRepository = servicioRepository;
    this.disponibilidadRepository = disponibilidadRepository;
    this.bloqueoRepository = bloqueoRepository;
    this.turnoRepository = turnoRepository;
  }

  @Transactional(readOnly = true)
  public DisponibilidadPublicaResponse consultarDisponibilidad(
      String slug,
      Long servicioId,
      LocalDate fecha,
      Long profesionalId) {
    if (fecha.isBefore(LocalDate.now())) {
      throw new IllegalArgumentException("No se puede consultar disponibilidad para fechas pasadas.");
    }

    // 1. Validar comercio y servicio activo perteneciente a ese comercio
    Comercio comercio = comercioRepository.findBySlugUrl(slug)
        .orElseThrow(() -> new ResourceNotFoundException("Comercio no encontrado."));

    Servicio servicio = servicioRepository.findByIdAndComercioIdAndActivoTrue(servicioId, comercio.getId())
        .orElseThrow(() -> new ResourceNotFoundException("Servicio no disponible en este comercio."));

    // 2. Convertir DayOfWeek de Java (1=Lunes..7=Domingo) al estándar
    // 0=Domingo..6=Sábado del SRS
    int diaSemanaSrs = fecha.getDayOfWeek().getValue() % 7;

    // 3. Obtener todas las franjas horarias de profesionales activos para ese día
    // de la semana
    List<DisponibilidadHoraria> franjasDelDia = disponibilidadRepository
        .findActivasByComercioAndDiaSemana(comercio.getId(), diaSemanaSrs);

    if (franjasDelDia.isEmpty()) {
      return new DisponibilidadPublicaResponse(
          slug, fecha, servicio.getId(), servicio.getDuracionMinutos(), List.of(), List.of());
    }

    // 4. Obtener bloqueos excepcionales (feriados/vacaciones) para esa fecha
    // puntual
    List<BloqueoExcepcional> bloqueosFecha = bloqueoRepository
        .findByComercioIdAndFecha(comercio.getId(), fecha);

    // Si existe un bloqueo global de día completo para todo el comercio
    // (profesional == null y horas == null)
    boolean comercioCerradoTodoElDia = bloqueosFecha.stream()
        .anyMatch(b -> b.getProfesional() == null && b.getHoraInicio() == null && b.getHoraFin() == null);

    if (comercioCerradoTodoElDia) {
      return new DisponibilidadPublicaResponse(
          slug, fecha, servicio.getId(), servicio.getDuracionMinutos(), List.of(), List.of());
    }

    // 5. Agrupar franjas por profesional para identificar quiénes trabajan
    // realmente ese día
    Map<Profesional, List<DisponibilidadHoraria>> franjasPorProfesional = franjasDelDia.stream()
        .collect(Collectors.groupingBy(
            DisponibilidadHoraria::getProfesional,
            LinkedHashMap::new,
            Collectors.toList()));

    // 6. Obtener turnos ocupados en la fecha (respetando expiración de 15 min en
    // PENDIENTE_PAGO - RN-02)
    LocalDateTime ahora = LocalDateTime.now();
    List<Turno> turnosOcupados = turnoRepository.findTurnosOcupadosEnFecha(comercio.getId(), fecha, ahora);

    // 7. Construir lista de profesionales disponibles ese día (descartando los
    // bloqueados todo el día)
    List<ProfesionalDisponibleResponse> profesionalesDisponibles = new ArrayList<>();
    // Mapa ordenado por horaInicio -> lista de IDs de profesionales que pueden
    // atender en ese horario
    Map<LocalTime, List<Long>> mapaSlotsUnificados = new TreeMap<>();

    for (Map.Entry<Profesional, List<DisponibilidadHoraria>> entry : franjasPorProfesional.entrySet()) {
      Profesional prof = entry.getKey();

      // Verificar si este profesional tiene bloqueo de día completo en esa fecha
      boolean profBloqueadoTodoElDia = bloqueosFecha.stream()
          .anyMatch(b -> b.getProfesional() != null
              && b.getProfesional().getId().equals(prof.getId())
              && b.getHoraInicio() == null
              && b.getHoraFin() == null);

      if (profBloqueadoTodoElDia) {
        continue;
      }

      // Siempre agregamos al profesional a la lista de profesionales que trabajan ese
      // día
      profesionalesDisponibles.add(ProfesionalDisponibleResponse.fromEntity(prof));

      // Si el cliente pidió un profesional puntual, solo calculamos slots para ese
      // profesional
      if (profesionalId != null && !prof.getId().equals(profesionalId)) {
        continue;
      }

      List<SlotDisponibleResponse> slotsProfesional = calcularSlotsParaProfesional(
          prof,
          entry.getValue(),
          bloqueosFecha,
          turnosOcupados,
          fecha,
          ahora,
          servicio.getDuracionMinutos());

      for (SlotDisponibleResponse slot : slotsProfesional) {
        mapaSlotsUnificados
            .computeIfAbsent(slot.horaInicio(), k -> new ArrayList<>())
            .add(prof.getId());
      }
    }

    // Si se envió un profesionalId específico que no trabaja ese día o no existe en
    // el local
    if (profesionalId != null && profesionalesDisponibles.stream().noneMatch(p -> p.id().equals(profesionalId))) {
      throw new ResourceNotFoundException("El profesional seleccionado no atiende en la fecha elegida.");
    }

    // 8. Transformar el mapa ordenado en la lista final de slots disponibles
    List<SlotDisponibleResponse> slotsFinales = mapaSlotsUnificados.entrySet().stream()
        .map(e -> new SlotDisponibleResponse(
            e.getKey(),
            e.getKey().plusMinutes(servicio.getDuracionMinutos()),
            e.getValue()))
        .toList();

    return new DisponibilidadPublicaResponse(
        slug,
        fecha,
        servicio.getId(),
        servicio.getDuracionMinutos(),
        profesionalesDisponibles,
        slotsFinales);
  }

  /**
   * Calcula los horarios de inicio válidos para un profesional puntual,
   * verificando que
   * entre la duración completa del servicio sin pisar turnos ocupados ni bloqueos
   * parciales.
   */
  private List<SlotDisponibleResponse> calcularSlotsParaProfesional(
      Profesional profesional,
      List<DisponibilidadHoraria> franjasLaborales,
      List<BloqueoExcepcional> bloqueosFecha,
      List<Turno> turnosOcupados,
      LocalDate fecha,
      LocalDateTime ahora,
      int duracionMinutos) {
    // Filtrar intervalos ocupados (turnos + bloqueos parciales) aplicables a este
    // profesional
    List<Intervalo> intervalosOcupados = new ArrayList<>();

    for (Turno turno : turnosOcupados) {
      if (turno.getProfesional().getId().equals(profesional.getId())) {
        intervalosOcupados.add(new Intervalo(turno.getHoraInicio(), turno.getHoraFin()));
      }
    }

    for (BloqueoExcepcional bloqueo : bloqueosFecha) {
      boolean aplicaAlProfesional = bloqueo.getProfesional() == null
          || bloqueo.getProfesional().getId().equals(profesional.getId());
      if (aplicaAlProfesional && bloqueo.getHoraInicio() != null && bloqueo.getHoraFin() != null) {
        intervalosOcupados.add(new Intervalo(bloqueo.getHoraInicio(), bloqueo.getHoraFin()));
      }
    }

    // Si la consulta es para hoy, no ofrecer horarios que ya pasaron
    LocalTime horaMinimaHoy = fecha.equals(ahora.toLocalDate())
        ? ahora.toLocalTime()
        : LocalTime.MIN;

    List<SlotDisponibleResponse> slots = new ArrayList<>();

    for (DisponibilidadHoraria franja : franjasLaborales) {
      LocalTime cursor = franja.getHoraInicio();

      // Avanzamos de a PASO_GRILLA_MINUTOS mientras el servicio completo quepa antes
      // de horaFin
      while (!cursor.plusMinutes(duracionMinutos).isAfter(franja.getHoraFin())) {
        LocalTime finCandidato = cursor.plusMinutes(duracionMinutos);

        boolean esHorarioFuturo = !cursor.isBefore(horaMinimaHoy);
        boolean estaLibre = esHorarioFuturo && sinSolapamiento(cursor, finCandidato, intervalosOcupados);

        if (estaLibre) {
          slots.add(new SlotDisponibleResponse(cursor, finCandidato, List.of(profesional.getId())));
        }

        // Evitar desbordamiento si cursor se acerca a medianoche
        LocalTime siguiente = cursor.plusMinutes(PASO_GRILLA_MINUTOS);
        if (!siguiente.isAfter(cursor)) {
          break;
        }
        cursor = siguiente;
      }
    }

    return slots;
  }

  /**
   * Comprueba si el rango [inicio, fin) se superpone con algún turno o bloqueo
   * existente.
   * Dos intervalos [A, B) y [C, D) se solapan si y solo si A < D y B > C.
   */
  private boolean sinSolapamiento(LocalTime inicio, LocalTime fin, List<Intervalo> ocupados) {
    for (Intervalo ocupado : ocupados) {
      if (inicio.isBefore(ocupado.fin()) && fin.isAfter(ocupado.inicio())) {
        return false;
      }
    }
    return true;
  }

  /**
   * Record auxiliar interno para representar tramos ocupados en memoria.
   */
  private record Intervalo(LocalTime inicio, LocalTime fin) {
  }
}