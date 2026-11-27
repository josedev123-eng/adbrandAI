// Como useState, pero el valor se recuerda mientras la pestaña esté abierta: si el administrador va a otra ventana y
// vuelve, encuentra sus filtros y búsquedas como los dejó. Es por sesión (otra cuenta empieza de cero).
import { useEffect, useState } from 'react'
import { leerToken } from '../services/sesionToken'

const memoria = new Map()

function clave(nombre) {
  return `${leerToken() ?? 'sin-sesion'}|${nombre}`
}

export function olvidarRecordados() {
  memoria.clear()
}

export function useRecordado(nombre, inicial) {
  const [valor, setValor] = useState(() => (memoria.has(clave(nombre)) ? memoria.get(clave(nombre)) : inicial))
  useEffect(() => {
    memoria.set(clave(nombre), valor)
  }, [nombre, valor])
  return [valor, setValor]
}
