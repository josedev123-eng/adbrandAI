// Model: anuncios automáticos del calendario (festivos y eventos propios).
import { apiRequest, TIEMPO_IA } from '../../../shared/services/apiClient'

// { activo, festivos: [{ codigo, nombre, fecha, activo }], listos: [{ id, nombre, fecha, contenidoId }] }
export function obtenerAnunciosAutomaticos() {
  return apiRequest('/anuncios-automaticos')
}

export function guardarAnunciosAutomaticos(activo, festivosExcluidos) {
  return apiRequest('/anuncios-automaticos', { method: 'PUT', body: { activo, festivosExcluidos } })
}

// El producto a promocionar en una fecha ("clave": código del festivo o CAMPANA_<id>): una línea y una foto opcional.
// "fotos": hasta 3 (data URL JPG o PNG); la primera es la principal.
export function guardarProducto(clave, descripcion, fotos = []) {
  return apiRequest(`/anuncios-automaticos/productos/${clave}`, { method: 'PUT', body: { descripcion, fotos } })
}

// Marca o desmarca el anuncio sugerido de un evento propio.
export function marcarEvento(campanaId, activo) {
  return apiRequest(`/anuncios-automaticos/eventos/${campanaId}`, { method: 'PUT', body: { activo } })
}

export function quitarProducto(clave) {
  return apiRequest(`/anuncios-automaticos/productos/${clave}`, { method: 'DELETE' })
}

// Para descubrir la función: { nuevo, proximaFecha: { codigo, nombre, fecha } | null } (solo si está apagada).
export function obtenerSugerencia() {
  return apiRequest('/anuncios-automaticos/sugerencia')
}

// "Ahora no": no se vuelve a mostrar ese aviso ("NUEVO" o "NAVIDAD-2026").
export function cerrarAviso(aviso) {
  return apiRequest('/anuncios-automaticos/avisos-cerrados', { method: 'POST', body: { aviso } })
}

// Demo: crea ya los anuncios como si hoy fuera "fecha" (AAAA-MM-DD). Devuelve { creados }.
export function simularFecha(fecha) {
  return apiRequest(`/anuncios-automaticos/simular?fecha=${fecha}`, { method: 'POST', tiempoMaximo: TIEMPO_IA })
}
