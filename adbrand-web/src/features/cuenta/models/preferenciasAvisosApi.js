// Model: preferencias de avisos de la empresa (las mismas que se cambian en la app móvil).
import { apiRequest } from '../../../shared/services/apiClient'

// { campanas, suscripciones, novedades, todasActivas }
export function obtenerPreferenciasAvisos() {
  return apiRequest('/notificaciones/preferencias')
}

// Cambia una sola casilla: campo = 'campanas' | 'suscripciones' | 'novedades'.
export function cambiarPreferenciaAviso(campo, valor) {
  return apiRequest('/notificaciones/preferencias', { method: 'PATCH', body: { [campo]: valor } })
}
