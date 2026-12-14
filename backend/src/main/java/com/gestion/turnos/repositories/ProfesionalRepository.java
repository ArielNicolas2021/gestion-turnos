package com.gestion.turnos.repositories;

import com.gestion.turnos.models.Profesional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProfesionalRepository extends JpaRepository<Profesional, Long> {

  List<Profesional> findByComercioIdOrderByNombreAsc(Long comercioId);

  Optional<Profesional> findByIdAndComercioId(Long id, Long comercioId);

  List<Profesional> findByComercioIdAndActivoTrueOrderByNombreAsc(Long comercioId);

  /**
   * Adquiere un bloqueo de escritura en BD (SELECT ... FOR UPDATE) sobre el
   * profesional
   * para serializar reservas concurrentes y evitar overbooking (RN-03).
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT p FROM Profesional p WHERE p.id = :id AND p.comercio.id = :comercioId AND p.activo = true")
  Optional<Profesional> findByIdAndComercioIdAndActivoTrueForUpdate(Long id, Long comercioId);
}