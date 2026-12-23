package com.gestion.turnos.events;

import java.time.LocalDate;
import java.time.LocalTime;

public record TurnoReprogramadoEvent(
    Long turnoId,
    String nombreComercio,
    String comercioTelefono,
    String comercioEmail,
    String clienteNombre,
    String clienteTelefono,
    String clienteEmail,
    String servicioNombre,
    String profesionalNombre,
    LocalDate fechaAnterior,
    LocalTime horaAnterior,
    LocalDate nuevaFecha,
    LocalTime nuevaHoraInicio,
    String tokenGestion) {
}