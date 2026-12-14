package com.gestion.turnos.repositories;

import com.gestion.turnos.models.Profesional;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProfesionalRepository extends JpaRepository<Profesional, Long> {

  List<Profesional> findByComercioIdOrderByNombreAsc(Long comercioId);

  Optional<Profesional> findByIdAndComercioId(Long id, Long comercioId);

  List<Profesional> findByComercioIdAndActivoTrueOrderByNombreAsc(Long comercioId);
}