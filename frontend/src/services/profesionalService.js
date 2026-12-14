import { apiRequest } from './api';

export const profesionalService = {
  getAll: () => apiRequest('/api/admin/profesionales'),

  create: (payload) =>
    apiRequest('/api/admin/profesionales', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  update: (id, payload) =>
    apiRequest(`/api/admin/profesionales/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  desactivar: (id) =>
    apiRequest(`/api/admin/profesionales/${id}/desactivar`, {
      method: 'PATCH',
    }),

  getHorarios: (id) => apiRequest(`/api/admin/profesionales/${id}/horarios`),

  saveHorarios: (id, franjas) =>
    apiRequest(`/api/admin/profesionales/${id}/horarios`, {
      method: 'PUT',
      body: JSON.stringify({ franjas }),
    }),
};