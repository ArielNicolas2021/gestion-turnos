package com.gestion.turnos.utils;

/**
 * Normaliza números telefónicos de Argentina al formato internacional E.164
 * sin el signo '+' requerido por WhatsApp Cloud API / Evolution API (ej:
 * 5491123456789).
 */
public final class TelefonoNormalizer {

  private TelefonoNormalizer() {
  }

  public static String normalizarArgentina(String rawTelefono) {
    if (rawTelefono == null || rawTelefono.isBlank()) {
      throw new IllegalArgumentException("El teléfono no puede estar vacío.");
    }

    String digitos = rawTelefono.replaceAll("\\D", "");

    // Ya viene en formato correcto: 549 + 10 dígitos (ej: 5491123456789)
    if (digitos.startsWith("549") && digitos.length() == 13) {
      return digitos;
    }

    // Viene con 54 pero sin el 9 móvil (ej: 541123456789 -> 5491123456789)
    if (digitos.startsWith("54") && digitos.length() == 12) {
      return "549" + digitos.substring(2);
    }

    // Quita prefijo nacional 0 inicial (ej: 011... -> 11...)
    if (digitos.startsWith("0")) {
      digitos = digitos.substring(1);
    }

    // Quita el 15 móvil después del código de área de 2, 3 o 4 dígitos
    if (digitos.length() == 12) {
      if (digitos.startsWith("1115")) {
        digitos = "11" + digitos.substring(4);
      } else if (digitos.substring(3, 5).equals("15")) {
        digitos = digitos.substring(0, 3) + digitos.substring(5);
      } else if (digitos.substring(4, 6).equals("15")) {
        digitos = digitos.substring(0, 4) + digitos.substring(6);
      }
    }

    if (digitos.length() == 10) {
      return "549" + digitos;
    }

    throw new IllegalArgumentException("Formato de teléfono inválido para Argentina: " + rawTelefono);
  }
}