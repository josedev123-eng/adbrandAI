// Lo que una pantalla quiere encontrar igual al volver de otra ventana (resultados de la IA, pedidos en curso).
// Vive en memoria mientras la pestaña esté abierta y es por sesión: si entra otra cuenta, no ve nada de la anterior.
import { leerToken } from './sesionToken'

const memoria = new Map()

function clave(nombre) {
  return `${leerToken() ?? 'sin-sesion'}|${nombre}`
}

export function leerMemoria(nombre) {
  return memoria.get(clave(nombre)) ?? null
}

// Mezcla los cambios con lo que ya había guardado.
export function guardarMemoria(nombre, cambios) {
  memoria.set(clave(nombre), { ...(memoria.get(clave(nombre)) ?? {}), ...cambios })
}

export function olvidarMemoria() {
  memoria.clear()
}
