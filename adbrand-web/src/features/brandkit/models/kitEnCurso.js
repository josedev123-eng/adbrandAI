// Model: el Kit de Marca que se está creando (o el último creado) y lo escrito en el formulario. Vive fuera de la
// pantalla: si el dueño va a otra ventana mientras la IA trabaja, el pedido sigue y, al volver, ve su kit (antes el
// formulario aparecía vacío y podía pedir otro kit sin querer). Es por sesión (otra cuenta no lo ve).
import { leerToken } from '../../../shared/services/sesionToken'

let actual = null // { dueno, formulario, promesa, kit }

function propio() {
  return actual && actual.dueno === leerToken() ? actual : null
}

export function leerKitEnCurso() {
  return propio()
}

export function guardarKitEnCurso(cambios) {
  actual = { ...(propio() ?? {}), dueno: leerToken(), ...cambios }
}

export function olvidarKitEnCurso() {
  actual = null
}
