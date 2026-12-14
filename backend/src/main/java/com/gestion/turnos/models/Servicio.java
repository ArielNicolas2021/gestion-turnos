package com.gestion.turnos.models;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "servicios", indexes = @Index(name = "idx_servicio_comercio", columnList = "comercio_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Servicio {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "comercio_id", nullable = false, foreignKey = @ForeignKey(name = "fk_servicio_comercio"))
  private Comercio comercio;

  @Column(nullable = false, length = 120)
  private String nombre;

  @Column(name = "descripcion_breve", length = 300)
  private String descripcionBreve;

  @Column(name = "duracion_minutos", nullable = false)
  private Integer duracionMinutos;

  @Column(name = "precio_total", nullable = false, precision = 12, scale = 2)
  private BigDecimal precioTotal;

  @Column(name = "monto_sena", nullable = false, precision = 12, scale = 2)
  @Builder.Default
  private BigDecimal montoSena = BigDecimal.ZERO;

  @Column(nullable = false)
  @Builder.Default
  private Boolean activo = true;

  @PrePersist
  @PreUpdate
  void validarPrecios() {
    if (duracionMinutos == null || duracionMinutos <= 0) {
      throw new IllegalArgumentException("La duración del servicio debe ser mayor a 0 minutos.");
    }
    if (montoSena.compareTo(precioTotal) > 0) {
      throw new IllegalArgumentException("El monto de la seña no puede superar el precio total.");
    }
  }
}