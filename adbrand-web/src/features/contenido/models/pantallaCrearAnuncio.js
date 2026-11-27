// Model: lo último que se veía en "Crear anuncio" (pedido, 4 opciones, anuncio elegido y sus versiones).
// Vive fuera de la pantalla: si el dueño va a Mi cuenta (u otra ventana) y vuelve, encuentra todo como lo dejó.
// Es por sesión: si entra otra cuenta en el mismo navegador, no ve lo de la anterior.
import { leerToken } from '../../../shared/services/sesionToken'

let guardado = null // { dueno, datos }

export function guardarPantallaCrearAnuncio(datos) {
  guardado = { dueno: leerToken(), datos }
}

export function leerPantallaCrearAnuncio() {
  if (!guardado || guardado.dueno !== leerToken()) return null
  return guardado.datos
}

export function olvidarPantallaCrearAnuncio() {
  guardado = null
}
