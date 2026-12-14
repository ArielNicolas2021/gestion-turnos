package com.gestion.turnos.models;

import com.gestion.turnos.models.enums.EstadoPago;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transacciones_sena", uniqueConstraints = {
    @UniqueConstraint(name = "uk_transaccion_turno", columnNames = "turno_id"),
    @UniqueConstraint(name = "uk_transaccion_id_externo", columnNames = "id_externo_pasarela")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransaccionSena {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @OneToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "turno_id", nullable = false, foreignKey = @ForeignKey(name = "fk_transaccion_turno"))
  private Turno turno;

  @Column(name = "id_externo_pasarela", length = 150)
  private String idExternoPasarela;

  @Column(name = "monto_abonado", nullable = false, precision = 12, scale = 2)
  private BigDecimal montoAbonado;

  @Enumerated(EnumType.STRING)
  @Column(name = "estado_pago", nullable = false, length = 30)
  @Builder.Default
  private EstadoPago estadoPago = EstadoPago.PENDIENTE;

  @Column(name = "fecha_pago")
  private LocalDateTime fechaPago;
}