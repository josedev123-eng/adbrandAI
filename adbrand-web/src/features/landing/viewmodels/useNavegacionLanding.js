// ViewModel: enlaces de la barra de la landing. Bajan suave a cada sección sin cambiar la URL (se queda en "/")
// y, en pantallas chicas, abren y cierran el menú ☰.
import { useEffect, useState } from 'react'

export const SECCIONES_LANDING = [
  { id: 'landing-pasos', texto: 'Cómo funciona' },
  { id: 'landing-galeria', texto: 'Ejemplos' },
  { id: 'landing-planes', texto: 'Planes' },
  { id: 'landing-preguntas', texto: 'Preguntas frecuentes' },
]

function prefiereSinMovimiento() {
  return typeof window.matchMedia === 'function' && window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

export function useNavegacionLanding() {
  const [menuAbierto, setMenuAbierto] = useState(false)

  // Con el menú abierto, Escape lo cierra.
  useEffect(() => {
    if (!menuAbierto) return undefined
    const alTeclear = (evento) => {
      if (evento.key === 'Escape') setMenuAbierto(false)
    }
    window.addEventListener('keydown', alTeclear)
    return () => window.removeEventListener('keydown', alTeclear)
  }, [menuAbierto])

  function irASeccion(id) {
    setMenuAbierto(false)
    const destino = document.getElementById(id)
    destino?.scrollIntoView?.({ behavior: prefiereSinMovimiento() ? 'auto' : 'smooth', block: 'start' })
  }

  return {
    secciones: SECCIONES_LANDING,
    menuAbierto,
    alternarMenu: () => setMenuAbierto((abierto) => !abierto),
    cerrarMenu: () => setMenuAbierto(false),
    irASeccion,
  }
}
