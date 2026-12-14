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
};