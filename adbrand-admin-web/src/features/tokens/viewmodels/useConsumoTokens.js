// ViewModel: consumo de tokens de IA por empresa en el mes actual (HU-17).
// Criterio 2: se vuelve a pedir solo cada 30 segundos, así cada generación nueva aparece sin volver a entrar.
import { useCallback, useEffect, useRef, useState } from 'react'
import { marcarAlertaLeida, obtenerConsumoActual } from '../models/tokensApi'

export const CADA_CUANTO_MS = 30_000
// Avisos de "cerca del límite" que el administrador ya revisó (en este navegador). Vuelven a salir si la empresa
// pasa de "cerca" (80 %) a "agotado" (100 %) o en el mes siguiente.
const REVISADAS = 'adbrand.admin.alertasRevisadas'

function leerRevisadas() {
  try {
    return new Set(JSON.parse(localStorage.getItem(REVISADAS) ?? '[]'))
  } catch {
    return new Set()
  }
}

export function claveAlerta(mes, alerta) {
  return `${mes}:${alerta.usuario_id}:${alerta.porcentaje >= 100 ? 'agotado' : 'cerca'}`
}
const ERROR_CARGA = 'No se pudo cargar el consumo de IA. Revisa que el servidor de administración esté encendido.'

export function useConsumoTokens() {
  const [consumo, setConsumo] = useState(null)
  const [error, setError] = useState(null)
  const [actualizando, setActualizando] = useState(false)
  const [revisadas, setRevisadas] = useState(leerRevisadas)
  // Evita guardar una respuesta que llega después de salir de la pantalla.
  const vigente = useRef(true)

  const pedir = useCallback(
    () =>
      obtenerConsumoActual()
        .then((datos) => {
          if (!vigente.current) return
          setConsumo(datos)
          setError(null)
        })
        .catch(() => {
          if (vigente.current) setError(ERROR_CARGA)
        })
        .finally(() => {
          if (vigente.current) setActualizando(false)
        }),
    [],
  )

  useEffect(() => {
    vigente.current = true
    pedir()
    const intervalo = setInterval(pedir, CADA_CUANTO_MS)
    // Al salir de la pantalla se deja de preguntar a Django.
    return () => {
      vigente.current = false
      clearInterval(intervalo)
    }
  }, [pedir])

  function actualizar() {
    setActualizando(true)
    return pedir()
  }

  // HU-19: marca la alerta como leída y la quita de la lista al instante.
  async function leerAlerta(id) {
    try {
      await marcarAlertaLeida(id)
      setConsumo((actual) => (actual ? { ...actual, alertas_admin: (actual.alertas_admin ?? []).filter((a) => a.id !== id) } : actual))
    } catch {
      setError('No se pudo marcar la alerta como leída.')
    }
  }

  // "Revisada": el aviso de esa empresa desaparece (y no vuelve hasta que cambie de tramo o de mes).
  function marcarRevisada(claves) {
    setRevisadas((actuales) => {
      const nuevas = new Set([...actuales, ...claves])
      try {
        localStorage.setItem(REVISADAS, JSON.stringify([...nuevas].slice(-500)))
      } catch {
        // Sin almacenamiento se ocultan solo mientras la página siga abierta.
      }
      return nuevas
    })
  }

  const alertasVisibles = (consumo?.alertas ?? []).filter((alerta) => !revisadas.has(claveAlerta(consumo?.mes, alerta)))

  return {
    consumo,
    cargando: consumo === null && !error,
    error,
    actualizando,
    actualizar,
    leerAlerta,
    alertasVisibles,
    marcarRevisada: (alertas) => marcarRevisada(alertas.map((alerta) => claveAlerta(consumo?.mes, alerta))),
  }
}
