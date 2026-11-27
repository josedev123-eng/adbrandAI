// Model: la campanita de avisos (anuncio listo, recordatorios, tokens, pagos, decisión del moderador).
import { apiRequest } from '../../../shared/services/apiClient'

// { sinLeer, avisos: [{ id, tipo, titulo, cuerpo, pantalla, leido, fecha }] }
export function obtenerAvisos() {
  return apiRequest('/avisos')
}

export function marcarAvisoLeido(id) {
  return apiRequest(`/avisos/${id}/leido`, { method: 'POST' })
}

export function marcarTodosLeidos() {
  return apiRequest('/avisos/leidos', { method: 'POST' })
}
