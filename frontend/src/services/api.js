const BASE_URL = import.meta.env.VITE_API_URL || 'https://undertook-culminate-rename.ngrok-free.dev';

/**
 * Cliente HTTP centralizado.
 * Maneja inyección de Bearer Token y parseo estándar RFC 9457 (ProblemDetail).
 */
export async function apiRequest(endpoint, options = {}) {
  const token = localStorage.getItem('token');

  const headers = {
    'Content-Type': 'application/json',
    ...(token && { Authorization: `Bearer ${token}` }),
    ...options.headers,
  };

  const response = await fetch(`${BASE_URL}${endpoint}`, {
    ...options,
    headers,
  });

  // Si la respuesta no tiene cuerpo (ej. 204), retornamos null
  const text = await response.text();
  const data = text ? JSON.parse(text) : null;

  if (!response.ok) {
    // Extrae el mensaje 'detail' del estándar RFC 9457 ProblemDetail
    const errorMessage = data?.detail || data?.title || 'Error inesperado en el servidor';
    throw new Error(errorMessage);
  }

  return data;
}