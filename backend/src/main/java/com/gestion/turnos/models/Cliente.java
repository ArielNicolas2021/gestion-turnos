package com.gestion.turnos.models;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "clientes", uniqueConstraints = {
    @UniqueConstraint(name = "uk_cliente_telefono", columnNames = "telefono_whatsapp")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cliente {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "nombre_completo", nullable = false, length = 120)
  private String nombreCompleto;

  @Column(name = "telefono_whatsapp", nullable = false, length = 30)
  private String telefonoWhatsapp;

  @Column(length = 150)
  private String email;

  @Column(name = "total_asistencias", nullable = false)
  @Builder.Default
  private Integer totalAsistencias = 0;

  @Column(name = "total_ausencias", nullable = false)
  @Builder.Default
  private Integer totalAusencias = 0;
}