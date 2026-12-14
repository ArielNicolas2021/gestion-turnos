import { apiRequest } from './api';

export const servicioService = {
  getAll: () => apiRequest('/api/admin/servicios'),

  create: (payload) =>
    apiRequest('/api/admin/servicios', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  update: (id, payload) =>
    apiRequest(`/api/admin/servicios/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  toggleActivo: (id, activoActual) =>
    apiRequest(`/api/admin/servicios/${id}/${activoActual ? 'desactivar' : 'activar'}`, {
      method: 'PATCH',
    }),
};