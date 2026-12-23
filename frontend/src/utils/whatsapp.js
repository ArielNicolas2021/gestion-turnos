/**
 * Deja únicamente dígitos (elimina espacios, guiones, paréntesis y '+').
 */
export function sanitizeWhatsapp(value = '') {
  return String(value).replace(/\D/g, '');
}

/**
 * Valida que el número incluya código de área (10 a 15 dígitos).
 * Acepta formatos como: +54 9 11 1234-5678, 5491112345678 o 1112345678.
 */
export function validateWhatsappConArea(value = '') {
  const digits = sanitizeWhatsapp(value);
  if (!digits) {
    return 'Ingresá un número de WhatsApp.';
  }
  if (digits.length < 10 || digits.length > 15) {
    return 'Incluí el código de área (entre 10 y 15 dígitos, ej. 5491166778899 o 1166778899).';
  }
  return null;
}

/**
 * Construye la URL wa.me prellenada para reenviar el link de gestión al cliente.
 */
export function buildWhatsappResendUrl({ telefono, turno, origin }) {
  let digits = sanitizeWhatsapp(telefono);
  // Si el número local tiene 10 dígitos (ej. 1166778899 en Argentina), antepone 549
  if (digits.length === 10) {
    digits = `549${digits}`;
  }

  const token = turno.tokenGestion || turno.token;
  const linkTurno = token ? `${origin}/turno/${token}` : `${origin}/r/${turno.comercioSlug || ''}`;
  const hora = turno.horaInicio ? turno.horaInicio.slice(0, 5) : '';
  const nombre = turno.clienteNombre || turno.nombreCliente || 'hola';

  const mensaje = [
    `Hola ${nombre}, te reenviamos los datos de tu turno:`,
    `• Servicio: ${turno.servicioNombre}`,
    `• Profesional: ${turno.profesionalNombre}`,
    `• Fecha: ${turno.fecha} a las ${hora} hs`,
    ``,
    `Gestioná, reprogramá o cancelá tu reserva desde acá:`,
    linkTurno,
  ].join('\n');

  return `https://wa.me/${digits}?text=${encodeURIComponent(mensaje)}`;
}