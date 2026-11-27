// ViewModel del carrusel de la landing: qué ejemplo se ve, avanzar o retroceder, y el avance solo cada 5 s.
// - Se pausa mientras el mouse está encima, mientras se toca o mientras tiene el foco del teclado.
// - Si el sistema pide "reducir movimiento", no avanza solo (se cambia con las flechas o los puntos).
import { useCallback, useEffect, useState } from 'react'

export const INTERVALO_CARRUSEL = 5000

function pideMenosMovimiento() {
  if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') return false
  return window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

export function useCarrusel(total, intervalo = INTERVALO_CARRUSEL) {
  const [indice, setIndice] = useState(0)
  const [pausado, setPausado] = useState(false)
  const [menosMovimiento] = useState(pideMenosMovimiento)

  const ir = useCallback((nuevo) => setIndice(((nuevo % total) + total) % total), [total])
  const siguiente = useCallback(() => setIndice((actual) => (actual + 1) % total), [total])
  const anterior = useCallback(() => setIndice((actual) => (actual - 1 + total) % total), [total])

  useEffect(() => {
    if (pausado || menosMovimiento || total < 2) return undefined
    const id = setInterval(siguiente, intervalo)
    return () => clearInterval(id)
  }, [pausado, menosMovimiento, total, intervalo, siguiente, indice])

  return {
    indice,
    pausado,
    avanzaSolo: !menosMovimiento,
    ir,
    siguiente,
    anterior,
    pausar: () => setPausado(true),
    reanudar: () => setPausado(false),
  }
}
