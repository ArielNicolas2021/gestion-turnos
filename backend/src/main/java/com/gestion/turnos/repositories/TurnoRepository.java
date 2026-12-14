package com.gestion.turnos.repositories;

import com.gestion.turnos.models.Turno;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface TurnoRepository extends JpaRepository<Turno, Long> {

  /**
   * Devuelve todos los turnos que bloquean horarios en una fecha dada.
   * Un turno PENDIENTE_PAGO solo bloquea si 'expiraEn' es posterior a 'ahora'
   * (RN-02).
   */
  @Query("""
          SELECT t FROM Turno t
          WHERE t.comercio.id = :comercioId
            AND t.fecha = :fecha
            AND (
                t.estado IN (
                    com.gestion.turnos.models.enums.EstadoTurno.CONFIRMADO,
                    com.gestion.turnos.models.enums.EstadoTurno.COMPLETADO,
                    com.gestion.turnos.models.enums.EstadoTurno.AUSENTE
                )
                OR (
                    t.estado = com.gestion.turnos.models.enums.EstadoTurno.PENDIENTE_PAGO
                    AND t.expiraEn > :ahora
                )
            )
      """)
  List<Turno> findTurnosOcupadosEnFecha(Long comercioId, LocalDate fecha, LocalDateTime ahora);
}