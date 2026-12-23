import { apiRequest } from './api';

export const configuracionNotificacionesService = {
  /**
   * GET /api/admin/configuracion/notificaciones
   */
  getConfiguracion: () => apiRequest('/api/admin/configuracion/notificaciones'),

  /**
   * PUT /api/admin/configuracion/notificaciones
   * @param {{ telefonoNotificaciones: string }} payload
   */
  guardarTelefonoAlertas: (payload) =>
    apiRequest('/api/admin/configuracion/notificaciones', {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
};