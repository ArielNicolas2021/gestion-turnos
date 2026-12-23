package com.gestion.turnos.events;

import java.time.LocalDate;
import java.time.LocalTime;

public record TurnoConfirmadoEvent(
    Long turnoId,
    String nombreComercio,
    String comercioTelefono,
    String comercioEmail,
    String clienteNombre,
    String clienteTelefono,
    String clienteEmail,
    String servicioNombre,
    String profesionalNombre,
    LocalDate fecha,
    LocalTime horaInicio,
    String estadoSena,
    String tokenGestion) {
}