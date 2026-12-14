package com.gestion.turnos.repositories;

import com.gestion.turnos.models.Turno;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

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
}