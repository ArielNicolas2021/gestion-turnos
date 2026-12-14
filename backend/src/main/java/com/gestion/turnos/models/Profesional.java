package com.gestion.turnos.models;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "profesionales", indexes = @Index(name = "idx_profesional_comercio", columnList = "comercio_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Profesional {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "comercio_id", nullable = false, foreignKey = @ForeignKey(name = "fk_profesional_comercio"))
  private Comercio comercio;

  @Column(nullable = false, length = 100)
  private String nombre;

  @Column(length = 100)
  private String especialidad;

  @Column(nullable = false)
  @Builder.Default
  private Boolean activo = true;
}