package com.gestion.turnos.utils;

import com.gestion.turnos.models.Turno;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

public final class WhatsAppLinkBuilder {

  private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
  private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

  private WhatsAppLinkBuilder() {
  }

  public static String construirLinkReenvio(Turno turno, String frontendBaseUrl) {
    try {
      String telefono = TelefonoNormalizer.normalizarArgentina(
          turno.getCliente().getTelefonoWhatsapp());
      String base = frontendBaseUrl.replaceAll("/+$", "");
      String urlGestion = base + "/turno/" + turno.getTokenGestion();

      String texto = "Hola %s! Te reenviamos el enlace de tu turno en %s (%s con %s) el %s a las %s hs: %s"
          .formatted(
              turno.getCliente().getNombreCompleto(),
              turno.getComercio().getNombreComercial(),
              turno.getServicio().getNombre(),
              turno.getProfesional().getNombre(),
              turno.getFecha().format(FORMATO_FECHA),
              turno.getHoraInicio().format(FORMATO_HORA),
              urlGestion);

      String textoCodificado = URLEncoder.encode(texto, StandardCharsets.UTF_8);
      return "https://wa.me/" + telefono + "?text=" + textoCodificado;
    } catch (IllegalArgumentException ex) {
      return null;
    }
  }
}