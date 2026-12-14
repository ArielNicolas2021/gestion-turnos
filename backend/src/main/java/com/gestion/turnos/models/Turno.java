package com.gestion.turnos.models;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

import com.gestion.turnos.models.enums.EstadoTurno;

@Entity
@Table(name = "turnos", uniqueConstraints = {
    @UniqueConstraint(name = "uk_turno_token_gestion", columnNames = "token_gestion")
}, indexes = {
    @Index(name = "idx_turno_agenda_prof_fecha", columnList = "profesional_id, fecha, estado"),
    @Index(name = "idx_turno_comercio_fecha", columnList = "comercio_id, fecha"),
    @Index(name = "idx_turno_expiracion", columnList = "estado, expira_en")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Turno {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "comercio_id", nullable = false, foreignKey = @ForeignKey(name = "fk_turno_comercio"))
  private Comercio comercio;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "profesional_id", nullable = false, foreignKey = @ForeignKey(name = "fk_turno_profesional"))
  private Profesional profesional;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "servicio_id", nullable = false, foreignKey = @ForeignKey(name = "fk_turno_servicio"))
  private Servicio servicio;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "cliente_id", nullable = false, foreignKey = @ForeignKey(name = "fk_turno_cliente"))
  private Cliente cliente;

  @Column(nullable = false)
  private LocalDate fecha;

  @Column(name = "hora_inicio", nullable = false)
  private LocalTime horaInicio;

  @Column(name = "hora_fin", nullable = false)
  private LocalTime horaFin;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 25)
  @Builder.Default
  private EstadoTurno estado = EstadoTurno.PENDIENTE_PAGO;

  @Column(name = "token_gestion", nullable = false, updatable = false, length = 36)
  private String tokenGestion;

  @Column(name = "expira_en")
  private LocalDateTime expiraEn;

  @Column(name = "reprogramado", nullable = false)
  @Builder.Default
  private Boolean reprogramado = false;

  @Column(name = "recordatorio_enviado", nullable = false)
  @Builder.Default
  private Boolean recordatorioEnviado = false;

  @Column(name = "fecha_creacion", nullable = false, updatable = false)
  private LocalDateTime fechaCreacion;

  @Version
  private Long version;

  @PrePersist
  void onCreate() {
    this.fechaCreacion = LocalDateTime.now();
    if (this.tokenGestion == null) {
      this.tokenGestion = UUID.randomUUID().toString();
    }
    if (this.estado == EstadoTurno.PENDIENTE_PAGO && this.expiraEn == null) {
      this.expiraEn = this.fechaCreacion.plusMinutes(15); // RN-02
    }
  }
}