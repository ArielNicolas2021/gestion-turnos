package com.gestion.turnos.models;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(
    name = "bloqueos_excepcionales",
    indexes = @Index(name = "idx_bloqueo_prof_fecha", columnList = "profesional_id, fecha")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BloqueoExcepcional {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comercio_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bloqueo_comercio"))
    private Comercio comercio;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profesional_id", foreignKey = @ForeignKey(name = "fk_bloqueo_profesional"))
    private Profesional profesional; // Null = aplica a todo el comercio (ej. feriado nacional)

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "hora_inicio")
    private LocalTime horaInicio; // Null = bloqueo de día completo

    @Column(name = "hora_fin")
    private LocalTime horaFin;

    @Column(length = 150)
    private String motivo;
}