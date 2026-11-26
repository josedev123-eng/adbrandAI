// Model: anuncios automáticos del calendario (festivos y eventos propios).
import { apiRequest, TIEMPO_IA } from '../../../shared/services/apiClient'

// { activo, festivos: [{ codigo, nombre, fecha, activo }], listos: [{ id, nombre, fecha, contenidoId }] }
export function obtenerAnunciosAutomaticos() {
  return apiRequest('/anuncios-automaticos')
}

export function guardarAnunciosAutomaticos(activo, festivosExcluidos) {
  return apiRequest('/anuncios-automaticos', { method: 'PUT', body: { activo, festivosExcluidos } })
}

// Demo: crea ya los anuncios como si hoy fuera "fecha" (AAAA-MM-DD). Devuelve { creados }.
export function simularFecha(fecha) {
  return apiRequest(`/anuncios-automaticos/simular?fecha=${fecha}`, { method: 'POST', tiempoMaximo: TIEMPO_IA })
}
