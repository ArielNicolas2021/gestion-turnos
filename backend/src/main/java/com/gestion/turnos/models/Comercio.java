package com.gestion.turnos.models;

import com.gestion.turnos.models.enums.EstadoSuscripcion;
import com.gestion.turnos.models.enums.PasarelaPago;
import com.gestion.turnos.security.CryptoConverter;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Entidad raíz del modelo Multi-Tenant (Tenant = Comercio).
 * Almacena las credenciales de Mercado Pago encriptadas en reposo (RN-08) para
 * que
 * cada local cobre sus señas directamente en su propia cuenta sin
 * intermediación.
 */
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

  /**
   * Access Token privado de Mercado Pago (ej. APP_USR-...).
   * Se encripta automáticamente con AES-256-GCM al persistirse en MySQL.
   */
  @Convert(converter = CryptoConverter.class)
  @Column(name = "mp_access_token", columnDefinition = "TEXT")
  private String mpAccessToken;

  /**
   * Public Key de Mercado Pago del comercio.
   * Se encripta automáticamente con AES-256-GCM al persistirse en MySQL.
   */
  @Convert(converter = CryptoConverter.class)
  @Column(name = "mp_public_key", columnDefinition = "TEXT")
  private String mpPublicKey;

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

  /**
   * Indica si el comercio ya tiene credenciales válidas de Mercado Pago
   * vinculadas.
   */
  public boolean tieneMercadoPagoConfigurado() {
    return this.pasarelaActiva == PasarelaPago.MERCADO_PAGO
        && this.mpAccessToken != null && !this.mpAccessToken.isBlank()
        && this.mpPublicKey != null && !this.mpPublicKey.isBlank();
  }
}