import { apiRequest } from './api';

export const publicTurnoService = {
  /**
   * GET /api/public/turnos/{token}
   */
  getDetalle: (token) => apiRequest(`/api/public/turnos/${token}`),

  /**
   * PATCH /api/public/turnos/{token}/cancelar
   */
  cancelar: (token) =>
    apiRequest(`/api/public/turnos/${token}/cancelar`, {
      method: 'PATCH',
    }),

  /**
   * PATCH /api/public/turnos/{token}/reprogramar
   * @param {string} token
   * @param {{ fecha: string, horaInicio: string, profesionalId: number | null }} payload
   */
  reprogramar: (token, payload) =>
    apiRequest(`/api/public/turnos/${token}/reprogramar`, {
      method: 'PATCH',
      body: JSON.stringify(payload),
    }),

  /**
   * POST /api/public/turnos/{token}/reintentar-pago
   * Regenera o devuelve el init_point vigente mientras no hayan pasado los 15 min
   */
  reintentarPago: (token) =>
    apiRequest(`/api/public/turnos/${token}/reintentar-pago`, {
      method: 'POST',
    }),
};