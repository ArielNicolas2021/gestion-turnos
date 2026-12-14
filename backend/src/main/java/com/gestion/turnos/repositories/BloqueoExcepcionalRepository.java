package com.gestion.turnos.repositories;

import com.gestion.turnos.models.BloqueoExcepcional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface BloqueoExcepcionalRepository extends JpaRepository<BloqueoExcepcional, Long> {

  /**
   * Trae tanto los bloqueos globales del comercio (profesional IS NULL, ej.
   * feriado)
   * como los bloqueos individuales de los profesionales en la fecha consultada.
   */
  @Query("""
          SELECT b FROM BloqueoExcepcional b
          WHERE b.comercio.id = :comercioId
            AND b.fecha = :fecha
      """)
  List<BloqueoExcepcional> findByComercioIdAndFecha(Long comercioId, LocalDate fecha);
}