package com.gestion.turnos.repositories;

import com.gestion.turnos.models.Turno;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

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

  /**
   * Verifica si existe algún turno ocupado (CONFIRMADO, COMPLETADO, AUSENTE o
   * PENDIENTE_PAGO vigente)
   * que se solape con el rango [horaInicio, horaFin) para un profesional puntual
   * en esa fecha.
   */
  @Query("""
          SELECT COUNT(t) > 0 FROM Turno t
          WHERE t.profesional.id = :profesionalId
            AND t.fecha = :fecha
            AND t.horaInicio < :horaFin
            AND t.horaFin > :horaInicio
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
  boolean existeSolapamientoParaProfesional(
      Long profesionalId,
      LocalDate fecha,
      LocalTime horaInicio,
      LocalTime horaFin,
      LocalDateTime ahora);

  /**
   * Busca un turno por su token único de autogestión cargando todas sus
   * relaciones
   * en una sola consulta SQL (evita consultas N+1).
   */
  @Query("""
          SELECT t FROM Turno t
          JOIN FETCH t.comercio
          JOIN FETCH t.profesional
          JOIN FETCH t.servicio
          JOIN FETCH t.cliente
          WHERE t.tokenGestion = :tokenGestion
      """)
  Optional<Turno> findDetalleByTokenGestion(String tokenGestion);

  /**
   * Lista los turnos de un comercio en una fecha puntual, filtrando opcionalmente
   * por profesionalId (si es null trae todos). Usa JOIN FETCH para evitar N+1.
   */
  @Query("""
          SELECT t FROM Turno t
          JOIN FETCH t.profesional p
          JOIN FETCH t.servicio s
          JOIN FETCH t.cliente c
          WHERE t.comercio.id = :comercioId
            AND t.fecha = :fecha
            AND (:profesionalId IS NULL OR p.id = :profesionalId)
          ORDER BY t.horaInicio ASC, p.nombre ASC
      """)
  List<Turno> findAgendaDiaria(Long comercioId, LocalDate fecha, Long profesionalId);

  /**
   * Busca un turno por ID verificando que pertenezca al comercio autenticado
   * (Multi-Tenant).
   */
  @Query("""
          SELECT t FROM Turno t
          JOIN FETCH t.profesional
          JOIN FETCH t.servicio
          JOIN FETCH t.cliente
          WHERE t.id = :turnoId
            AND t.comercio.id = :comercioId
      """)
  Optional<Turno> findByIdAndComercioIdWithDetails(Long turnoId, Long comercioId);

  /**
   * Obtiene el turno con bloqueo pesimista (SELECT ... FOR UPDATE) y sus
   * relaciones
   * cargadas para procesar el Webhook de pago de forma atómica e idempotente.
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("""
          SELECT t FROM Turno t
          JOIN FETCH t.comercio
          JOIN FETCH t.servicio
          JOIN FETCH t.profesional
          JOIN FETCH t.cliente
          WHERE t.id = :turnoId
      """)
  Optional<Turno> findByIdForUpdateWithDetails(Long turnoId);

  /**
   * Verifica si existe algún otro turno ocupado que se solape con [horaInicio,
   * horaFin)
   * para un profesional en una fecha, excluyendo el propio turno que se está
   * reprogramando.
   */
  @Query("""
          SELECT COUNT(t) > 0 FROM Turno t
          WHERE t.profesional.id = :profesionalId
            AND t.id <> :turnoIdExcluido
            AND t.fecha = :fecha
            AND t.horaInicio < :horaFin
            AND t.horaFin > :horaInicio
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
  boolean existeSolapamientoExcluyendoTurno(
      Long profesionalId,
      Long turnoIdExcluido,
      LocalDate fecha,
      LocalTime horaInicio,
      LocalTime horaFin,
      LocalDateTime ahora);

  /**
   * Marca como EXPIRADO en una única sentencia SQL todos los turnos en estado
   * PENDIENTE_PAGO
   * cuya fecha de creación superó los 15 minutos (RN-02).
   *
   * clearAutomatically = true limpia el contexto de persistencia de Hibernate
   * tras el UPDATE
   * para evitar lecturas cacheadas obsoletas en la misma transacción.
   *
   * @param limiteCreacion Timestamp equivalente a (ahora - 15 minutos)
   * @param ahora          Timestamp actual
   * @return Cantidad de turnos expirados y liberados en esta ejecución
   */
  @Modifying(clearAutomatically = true)
  @Query("""
          UPDATE Turno t
          SET t.estado = com.gestion.turnos.models.enums.EstadoTurno.EXPIRADO,
              t.expiraEn = null
          WHERE t.estado = com.gestion.turnos.models.enums.EstadoTurno.PENDIENTE_PAGO
            AND (
                t.fechaCreacion <= :limiteCreacion
                OR (t.expiraEn IS NOT NULL AND t.expiraEn <= :ahora)
            )
      """)
  int expirarTurnosImpagosVencidos(LocalDateTime limiteCreacion, LocalDateTime ahora);

  @Query("""
      SELECT t FROM Turno t
      JOIN FETCH t.comercio
      JOIN FETCH t.cliente
      JOIN FETCH t.servicio
      JOIN FETCH t.profesional
      WHERE t.estado = com.gestion.turnos.models.enums.EstadoTurno.CONFIRMADO
        AND t.recordatorioEnviado = false
        AND t.fecha BETWEEN :fechaDesde AND :fechaHasta
      """)
  List<Turno> findPendientesRecordatorio(
      @Param("fechaDesde") LocalDate fechaDesde,
      @Param("fechaHasta") LocalDate fechaHasta);
}