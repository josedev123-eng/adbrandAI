// Animación de entrada al hacer scroll: el bloque aparece con un fade y sube un poco cuando entra en pantalla.
// Usa IntersectionObserver (sin librerías). Si el navegador no lo tiene o el sistema pide "reducir movimiento",
// el bloque se muestra de una vez. Los estilos están en sistema-diseno.css (.aparecer).
import { useEffect, useRef, useState } from 'react'

function mostrarDeUnaVez() {
  if (typeof window === 'undefined' || typeof window.IntersectionObserver !== 'function') return true
  return typeof window.matchMedia === 'function' && window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

export default function Aparecer({ as: Etiqueta = 'div', className = '', children, ...resto }) {
  const ref = useRef(null)
  const [visible, setVisible] = useState(mostrarDeUnaVez)

  useEffect(() => {
    if (visible || !ref.current) return undefined
    const observador = new window.IntersectionObserver(
      (entradas) => {
        if (entradas.some((entrada) => entrada.isIntersecting)) {
          setVisible(true)
          observador.disconnect()
        }
      },
      { threshold: 0.15 },
    )
    observador.observe(ref.current)
    return () => observador.disconnect()
  }, [visible])

  const clases = ['aparecer', visible ? 'aparecer-visible' : '', className].filter(Boolean).join(' ')
  return (
    <Etiqueta ref={ref} className={clases} {...resto}>
      {children}
    </Etiqueta>
  )
}
