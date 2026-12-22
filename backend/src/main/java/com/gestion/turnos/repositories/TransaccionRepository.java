package com.gestion.turnos.repositories;

import com.gestion.turnos.models.Transaccion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TransaccionRepository extends JpaRepository<Transaccion, Long> {
  Optional<Transaccion> findByTurnoId(Long turnoId);

  List<Transaccion> findByTurnoIdIn(List<Long> turnoIds);

  Optional<Transaccion> findByExternalPaymentId(String externalPaymentId);

  boolean existsByExternalPaymentId(String externalPaymentId);
}