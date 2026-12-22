import { apiRequest } from './api';

export const configuracionPagosService = {
  /**
   * GET /api/admin/configuracion/pagos
   * Consulta el estado actual de la vinculación con Mercado Pago
   */
  getEstadoPagos: () => apiRequest('/api/admin/configuracion/pagos'),

  /**
   * PUT /api/admin/configuracion/pagos
   * Valida y guarda las credenciales de Mercado Pago
   * @param {{ mpAccessToken: string, mpPublicKey: string }} payload
   */
  guardarCredenciales: (payload) =>
    apiRequest('/api/admin/configuracion/pagos', {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
};