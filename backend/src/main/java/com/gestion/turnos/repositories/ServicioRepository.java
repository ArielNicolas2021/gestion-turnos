package com.gestion.turnos.repositories;

import com.gestion.turnos.models.Servicio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ServicioRepository extends JpaRepository<Servicio, Long> {

  /**
   * Lista todos los servicios pertenecientes exclusivamente al comercio
   * autenticado.
   */
  List<Servicio> findByComercioIdOrderByNombreAsc(Long comercioId);

  /**
   * Busca un servicio verificando que pertenezca al tenant actual.
   */
  Optional<Servicio> findByIdAndComercioId(Long id, Long comercioId);

  Optional<Servicio> findByIdAndComercioIdAndActivoTrue(Long id, Long comercioId);
}