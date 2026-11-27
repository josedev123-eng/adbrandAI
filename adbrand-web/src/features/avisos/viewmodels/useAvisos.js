// ViewModel: la campanita 🔔. Pide los avisos al abrir cada pantalla y cada minuto; al tocar uno se marca como
// leído y lleva a su pantalla. Si el servidor falla, la campanita simplemente no muestra nada nuevo.
import { useCallback, useEffect, useState } from 'react'
import { marcarAvisoLeido, marcarTodosLeidos, obtenerAvisos } from '../models/avisosApi'

export const CADA_CUANTO_MS = 60_000

export function useAvisos(pantalla, irA) {
  const [bandeja, setBandeja] = useState({ sinLeer: 0, avisos: [] })
  const [abierta, setAbierta] = useState(false)

  const pedir = useCallback(() => {
    obtenerAvisos()
      .then((datos) => datos && setBandeja({ sinLeer: datos.sinLeer ?? 0, avisos: datos.avisos ?? [] }))
      .catch(() => {})
  }, [])

  useEffect(() => {
    pedir()
    const intervalo = setInterval(pedir, CADA_CUANTO_MS)
    return () => clearInterval(intervalo)
  }, [pedir, pantalla])

  function abrirAviso(aviso) {
    setAbierta(false)
    if (!aviso.leido) {
      setBandeja((actual) => ({
        sinLeer: Math.max(0, actual.sinLeer - 1),
        avisos: actual.avisos.map((a) => (a.id === aviso.id ? { ...a, leido: true } : a)),
      }))
      marcarAvisoLeido(aviso.id).catch(() => {})
    }
    if (aviso.pantalla) irA?.(aviso.pantalla)
  }

  function leerTodos() {
    setBandeja((actual) => ({ sinLeer: 0, avisos: actual.avisos.map((a) => ({ ...a, leido: true })) }))
    marcarTodosLeidos().catch(() => {})
  }

  return {
    avisos: bandeja.avisos,
    sinLeer: bandeja.sinLeer,
    abierta,
    alternar: () => setAbierta((actual) => !actual),
    cerrar: () => setAbierta(false),
    abrirAviso,
    leerTodos,
  }
}
