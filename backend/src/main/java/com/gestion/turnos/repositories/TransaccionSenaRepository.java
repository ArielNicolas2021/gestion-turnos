package com.gestion.turnos.repositories;

import com.gestion.turnos.models.TransaccionSena;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TransaccionSenaRepository extends JpaRepository<TransaccionSena, Long> {
  Optional<TransaccionSena> findByTurnoId(Long turnoId);

  List<TransaccionSena> findByTurnoIdIn(List<Long> turnoIds);
}