package com.gestion.turnos.services;

public interface NotificacionService {
  void enviarMensaje(String telefonoDestino, String emailDestino, String asunto, String cuerpo);
}