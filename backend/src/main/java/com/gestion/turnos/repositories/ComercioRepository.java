package com.gestion.turnos.repositories;

import com.gestion.turnos.models.Comercio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ComercioRepository extends JpaRepository<Comercio, Long> {
  Optional<Comercio> findByEmail(String email);

  Optional<Comercio> findBySlugUrl(String slugUrl);

  boolean existsByEmail(String email);

  boolean existsBySlugUrl(String slugUrl);
}