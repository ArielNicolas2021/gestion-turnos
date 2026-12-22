package com.gestion.turnos.models;

import com.gestion.turnos.models.enums.EstadoPago;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entidad financiera que audita el cobro y destino de la seña asociada a un
 * Turno.
 * Soporta los estados PENDIENTE, APROBADO, RETENIDO (cancelación tardía /
 * No-Show)
 * y APLICADO_A_REPROGRAMACION (cancelación en término con saldo a favor).
 */
@Entity
@Table(name = "transacciones", uniqueConstraints = {
    @UniqueConstraint(name = "uk_transaccion_turno", columnNames = "turno_id"),
    @UniqueConstraint(name = "uk_transaccion_external_payment_id", columnNames = "external_payment_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaccion {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @OneToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "turno_id", nullable = false, foreignKey = @ForeignKey(name = "fk_transaccion_turno"))
  private Turno turno;

  /**
   * Identificador único del pago emitido por Mercado Pago (payment.id).
   * Tiene restricción UNIQUE para garantizar idempotencia ante reintentos de
   * Webhooks.
   */
  @Column(name = "external_payment_id", length = 150)
  private String externalPaymentId;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal monto;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  @Builder.Default
  private EstadoPago estado = EstadoPago.PENDIENTE;

  @Column(name = "fecha_pago")
  private LocalDateTime fechaPago;
}