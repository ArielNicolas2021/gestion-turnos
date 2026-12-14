package com.gestion.turnos.models;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

import com.gestion.turnos.models.enums.EstadoSuscripcion;
import com.gestion.turnos.models.enums.PasarelaPago;

@Entity
@Table(name = "comercios", uniqueConstraints = {
    @UniqueConstraint(name = "uk_comercio_slug", columnNames = "slug_url"),
    @UniqueConstraint(name = "uk_comercio_email", columnNames = "email")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Comercio {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "nombre_comercial", nullable = false, length = 120)
  private String nombreComercial;

  @Column(name = "slug_url", nullable = false, length = 100)
  private String slugUrl;

  @Column(name = "telefono_notificaciones", nullable = false, length = 30)
  private String telefonoNotificaciones;

  @Column(nullable = false, length = 150)
  private String email;

  @Column(name = "password_hash", nullable = false)
  private String passwordHash;

  @Column(name = "horas_minimas_cancelacion", nullable = false)
  @Builder.Default
  private Integer horasMinimasCancelacion = 24;

  @Enumerated(EnumType.STRING)
  @Column(name = "pasarela_activa", length = 30)
  private PasarelaPago pasarelaActiva;

  @Column(name = "credenciales_pasarela", columnDefinition = "TEXT")
  private String credencialesPasarela;

  @Enumerated(EnumType.STRING)
  @Column(name = "estado_suscripcion", nullable = false, length = 25)
  @Builder.Default
  private EstadoSuscripcion estadoSuscripcion = EstadoSuscripcion.PRUEBA;

  @Column(name = "fecha_creacion", nullable = false, updatable = false)
  private LocalDateTime fechaCreacion;

  @PrePersist
  void onCreate() {
    this.fechaCreacion = LocalDateTime.now();
  }
}