import { apiRequest } from './api';

export const publicBookingService = {
  /**
   * GET /api/public/{slug}
   * Devuelve { nombreComercial, slugUrl, horasMinimasCancelacion, servicios }
   */
  getComercioPublico: (slug) => apiRequest(`/api/public/${slug}`),

  /**
   * GET /api/public/{slug}/disponibilidad?servicioId=1&fecha=2026-12-16&profesionalId=optional
   */
  getDisponibilidad: (slug, { servicioId, fecha, profesionalId }) => {
    const params = new URLSearchParams({
      servicioId: String(servicioId),
      fecha,
    });
    if (profesionalId) {
      params.append('profesionalId', String(profesionalId));
    }
    return apiRequest(`/api/public/${slug}/disponibilidad?${params.toString()}`);
  },

  /**
   * POST /api/public/{slug}/reservas
   */
  crearReserva: (slug, payload) =>
    apiRequest(`/api/public/${slug}/reservas`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
};