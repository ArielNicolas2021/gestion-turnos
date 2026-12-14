package com.gestion.turnos.services;

import com.gestion.turnos.dtos.profesionales.*;
import com.gestion.turnos.exceptions.ResourceNotFoundException;
import com.gestion.turnos.models.Comercio;
import com.gestion.turnos.models.DisponibilidadHoraria;
import com.gestion.turnos.models.Profesional;
import com.gestion.turnos.repositories.ComercioRepository;
import com.gestion.turnos.repositories.DisponibilidadHorariaRepository;
import com.gestion.turnos.repositories.ProfesionalRepository;
import com.gestion.turnos.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Gestiona el alta de profesionales/recursos y la configuración de sus grillas
 * horarias semanales recurrentes (RF-03).
 */
@Service
public class ProfesionalService {

  private final ProfesionalRepository profesionalRepository;
  private final DisponibilidadHorariaRepository disponibilidadRepository;
  private final ComercioRepository comercioRepository;
  private final TenantContext tenantContext;

  public ProfesionalService(
      ProfesionalRepository profesionalRepository,
      DisponibilidadHorariaRepository disponibilidadRepository,
      ComercioRepository comercioRepository,
      TenantContext tenantContext) {
    this.profesionalRepository = profesionalRepository;
    this.disponibilidadRepository = disponibilidadRepository;
    this.comercioRepository = comercioRepository;
    this.tenantContext = tenantContext;
  }

  @Transactional(readOnly = true)
  public List<ProfesionalResponse> listarMisProfesionales() {
    Long comercioId = tenantContext.getCurrentComercioId();
    return profesionalRepository.findByComercioIdOrderByNombreAsc(comercioId)
        .stream()
        .map(ProfesionalResponse::fromEntity)
        .toList();
  }

  @Transactional
  public ProfesionalResponse crearProfesional(ProfesionalRequest request) {
    Long comercioId = tenantContext.getCurrentComercioId();
    Comercio comercioRef = comercioRepository.getReferenceById(comercioId);

    Profesional profesional = Profesional.builder()
        .comercio(comercioRef)
        .nombre(request.nombre().trim())
        .especialidad(request.especialidad() != null ? request.especialidad().trim() : null)
        .activo(true)
        .build();

    return ProfesionalResponse.fromEntity(profesionalRepository.save(profesional));
  }

  @Transactional
  public ProfesionalResponse editarProfesional(Long profesionalId, ProfesionalRequest request) {
    Long comercioId = tenantContext.getCurrentComercioId();
    Profesional profesional = obtenerProfesionalDelComercio(profesionalId, comercioId);

    profesional.setNombre(request.nombre().trim());
    profesional.setEspecialidad(request.especialidad() != null ? request.especialidad().trim() : null);

    return ProfesionalResponse.fromEntity(profesionalRepository.save(profesional));
  }

  @Transactional
  public ProfesionalResponse cambiarEstadoProfesional(Long profesionalId, boolean activo) {
    Long comercioId = tenantContext.getCurrentComercioId();
    Profesional profesional = obtenerProfesionalDelComercio(profesionalId, comercioId);

    profesional.setActivo(activo);
    return ProfesionalResponse.fromEntity(profesionalRepository.save(profesional));
  }

  @Transactional(readOnly = true)
  public List<DisponibilidadResponse> obtenerGrillaSemanal(Long profesionalId) {
    Long comercioId = tenantContext.getCurrentComercioId();
    obtenerProfesionalDelComercio(profesionalId, comercioId);

    return disponibilidadRepository
        .findByProfesionalIdAndComercioIdOrderByDiaSemanaAscHoraInicioAsc(profesionalId, comercioId)
        .stream()
        .map(DisponibilidadResponse::fromEntity)
        .toList();
  }

  /**
   * Reemplaza de forma atómica la grilla horaria semanal completa del
   * profesional.
   * Valida que cada franja sea coherente (horaFin > horaInicio) y que no existan
   * franjas superpuestas dentro del mismo día de la semana.
   */
  @Transactional
  public List<DisponibilidadResponse> configurarGrillaSemanal(Long profesionalId, GrillaSemanalRequest request) {
    Long comercioId = tenantContext.getCurrentComercioId();
    Profesional profesional = obtenerProfesionalDelComercio(profesionalId, comercioId);
    Comercio comercioRef = comercioRepository.getReferenceById(comercioId);

    validarFranjasSinSolapamiento(request.franjas());

    // Limpiamos la grilla anterior y persistimos la nueva en la misma transacción
    disponibilidadRepository.deleteAllByProfesionalIdAndComercioId(profesionalId, comercioId);

    List<DisponibilidadHoraria> nuevasFranjas = request.franjas().stream()
        .map(f -> DisponibilidadHoraria.builder()
            .comercio(comercioRef)
            .profesional(profesional)
            .diaSemana(f.diaSemana())
            .horaInicio(f.horaInicio())
            .horaFin(f.horaFin())
            .build())
        .toList();

    return disponibilidadRepository.saveAll(nuevasFranjas)
        .stream()
        .sorted(Comparator.comparing(DisponibilidadHoraria::getDiaSemana)
            .thenComparing(DisponibilidadHoraria::getHoraInicio))
        .map(DisponibilidadResponse::fromEntity)
        .toList();
  }

  private Profesional obtenerProfesionalDelComercio(Long profesionalId, Long comercioId) {
    return profesionalRepository.findByIdAndComercioId(profesionalId, comercioId)
        .orElseThrow(() -> new ResourceNotFoundException("Profesional no encontrado en este comercio."));
  }

  /**
   * Agrupa las franjas por día (0-6), las ordena por horaInicio y verifica que
   * ninguna franja comience antes de que termine la anterior.
   */
  private void validarFranjasSinSolapamiento(List<FranjaHorariaRequest> franjas) {
    Map<Integer, List<FranjaHorariaRequest>> porDia = franjas.stream()
        .collect(Collectors.groupingBy(FranjaHorariaRequest::diaSemana));

    for (Map.Entry<Integer, List<FranjaHorariaRequest>> entry : porDia.entrySet()) {
      List<FranjaHorariaRequest> ordenadas = entry.getValue().stream()
          .sorted(Comparator.comparing(FranjaHorariaRequest::horaInicio))
          .toList();

      for (int i = 0; i < ordenadas.size(); i++) {
        FranjaHorariaRequest actual = ordenadas.get(i);
        if (!actual.horaFin().isAfter(actual.horaInicio())) {
          throw new IllegalArgumentException(
              "En el día " + entry.getKey() + ", la hora de fin debe ser posterior a la de inicio.");
        }
        if (i > 0) {
          FranjaHorariaRequest anterior = ordenadas.get(i - 1);
          if (actual.horaInicio().isBefore(anterior.horaFin())) {
            throw new IllegalArgumentException(
                "Existen franjas horarias superpuestas en el día " + entry.getKey() + ".");
          }
        }
      }
    }
  }
}