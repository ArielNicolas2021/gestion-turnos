import { apiRequest } from './api';

export const adminAgendaService = {
  /**
   * GET /api/admin/agenda?fecha=YYYY-MM-DD&profesionalId=optional
   * Devuelve métricas del día + array `turnos` ordenados cronológicamente
   */
  getAgendaDelDia: ({ fecha, profesionalId }) => {
    const params = new URLSearchParams({ fecha });
    if (profesionalId) {
      params.append('profesionalId', String(profesionalId));
    }
    return apiRequest(`/api/admin/agenda?${params.toString()}`);
  },

  /**
   * GET /api/admin/agenda/turnos/{id}
   * Devuelve el detalle completo de un turno (incluye datos de pasarela y cliente)
   */
  getDetalleTurno: (id) => apiRequest(`/api/admin/agenda/turnos/${id}`),

  /**
   * PATCH /api/admin/agenda/turnos/{id}/completar
   * Marca el turno como COMPLETADO y suma +1 asistencia al cliente
   */
  marcarCompletado: (id) =>
    apiRequest(`/api/admin/agenda/turnos/${id}/completar`, {
      method: 'PATCH',
    }),

  /**
   * PATCH /api/admin/agenda/turnos/{id}/ausente
   * Marca el turno como AUSENTE, suma +1 ausencia al cliente y pasa la seña a RETENIDO
   */
  marcarAusente: (id) =>
    apiRequest(`/api/admin/agenda/turnos/${id}/ausente`, {
      method: 'PATCH',
    }),
};