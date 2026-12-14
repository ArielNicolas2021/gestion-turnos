package com.gestion.turnos.models.enums;

public enum EstadoTurno {
  PENDIENTE_PAGO,
  CONFIRMADO,
  CANCELADO,
  COMPLETADO,
  AUSENTE,
  EXPIRADO // Requerido por RN-02 (expiración tras 15 min sin pago)
}
