package com.gestion.turnos.repositories;

import com.gestion.turnos.models.DisponibilidadHoraria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DisponibilidadHorariaRepository extends JpaRepository<DisponibilidadHoraria, Long> {

  List<DisponibilidadHoraria> findByProfesionalIdAndComercioIdOrderByDiaSemanaAscHoraInicioAsc(
      Long profesionalId,
      Long comercioId);

  /**
   * Elimina de forma masiva (1 sola sentencia DELETE en SQL) la grilla anterior
   * antes de insertar la nueva configuración semanal del profesional.
   */
  @Modifying
  @Query("DELETE FROM DisponibilidadHoraria d WHERE d.profesional.id = :profesionalId AND d.comercio.id = :comercioId")
  void deleteAllByProfesionalIdAndComercioId(Long profesionalId, Long comercioId);

  @Query("""
          SELECT d FROM DisponibilidadHoraria d
          JOIN FETCH d.profesional p
          WHERE d.comercio.id = :comercioId
            AND d.diaSemana = :diaSemana
            AND p.activo = true
          ORDER BY p.nombre ASC, d.horaInicio ASC
      """)
  List<DisponibilidadHoraria> findActivasByComercioAndDiaSemana(Long comercioId, Integer diaSemana);
}