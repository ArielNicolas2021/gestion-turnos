import { apiRequest } from './api';

export const authService = {
  /**
   * POST /api/auth/login
   * @param {{ email: string, password: string }} credentials
   */
  login: (credentials) =>
    apiRequest('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify(credentials),
    }),

  /**
   * POST /api/auth/register
   * @param {{ nombreComercial: string, telefonoNotificaciones: string, email: string, password: string }} payload
   */
  register: (payload) =>
    apiRequest('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
};