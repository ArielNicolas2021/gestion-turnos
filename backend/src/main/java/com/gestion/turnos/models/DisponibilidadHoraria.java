package com.gestion.turnos.models;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalTime;

@Entity
@Table(name = "disponibilidades_horarias", indexes = {
    @Index(name = "idx_disp_comercio", columnList = "comercio_id"),
    @Index(name = "idx_disp_profesional_dia", columnList = "profesional_id, dia_semana")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DisponibilidadHoraria {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "comercio_id", nullable = false, foreignKey = @ForeignKey(name = "fk_disp_comercio"))
  private Comercio comercio;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "profesional_id", nullable = false, foreignKey = @ForeignKey(name = "fk_disp_profesional"))
  private Profesional profesional;

  /**
   * 0 = Domingo, 1 = Lunes, ..., 6 = Sábado (según especificación 0-6 del SRS)
   */
  @Column(name = "dia_semana", nullable = false)
  private Integer diaSemana;

  @Column(name = "hora_inicio", nullable = false)
  private LocalTime horaInicio;

  @Column(name = "hora_fin", nullable = false)
  private LocalTime horaFin;

  @PrePersist
  @PreUpdate
  void validarRango() {
    if (diaSemana < 0 || diaSemana > 6) {
      throw new IllegalArgumentException("El día de la semana debe estar entre 0 y 6.");
    }
    if (!horaFin.isAfter(horaInicio)) {
      throw new IllegalArgumentException("La hora de fin debe ser posterior a la hora de inicio.");
    }
  }
}