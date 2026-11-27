// View: carrusel de ejemplos de anuncios en la landing. La lógica (qué ejemplo se ve, el avance cada 5 s
// y la pausa) está en useCarrusel. Se maneja con las flechas, los puntos, las flechas del teclado
// y deslizando el dedo en el celular. Los ejemplos están hechos con CSS (no descargan imágenes).
import { useRef } from 'react'
import { useCarrusel } from '../viewmodels/useCarrusel'

// Los colores de cada negocio van solo dentro de su anuncio (nunca en la interfaz de AdBrand.AI).
export const EJEMPLOS = [
  {
    negocio: 'Panadería Doña Rosa',
    iniciales: 'DR',
    red: 'Instagram · Programado vie 10:00',
    grande: '2x1',
    chico: 'en pan de yema',
    texto: '¡Este viernes el pan de yema viene doble! 🥐 Trae a quien quieras y llévate 2x1 recién salido del horno.',
    colores: { '--ejemplo-fondo': '#6e3b1e', '--ejemplo-texto': '#fff4e6', '--ejemplo-avatar': '#a8541a' },
  },
  {
    negocio: 'Bodega San Martín',
    iniciales: 'SM',
    red: 'Facebook · Programado lun 07:30',
    grande: 'S/ 9.90',
    chico: 'combo desayuno',
    texto: 'Pan, palta y café para empezar la semana con todo ☕ Pásate antes del trabajo, te lo dejamos listo.',
    colores: { '--ejemplo-fondo': '#14532d', '--ejemplo-texto': '#ecfdf3', '--ejemplo-avatar': '#15803d' },
  },
  {
    negocio: 'Café Central',
    iniciales: 'CC',
    red: 'Instagram · Programado mar 16:00',
    grande: 'S/ 5',
    chico: 'martes de capuchino',
    texto: 'Los martes tu capuchino cuesta S/ 5 🎉 Ven con tu laptop, hay wifi y enchufes en todas las mesas.',
    colores: { '--ejemplo-fondo': '#1e3a5f', '--ejemplo-texto': '#eef6ff', '--ejemplo-avatar': '#2563a8' },
  },
]

function Flecha({ izquierda }) {
  return (
    <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d={izquierda ? 'M15 18l-6-6 6-6' : 'M9 18l6-6-6-6'} />
    </svg>
  )
}

export default function CarruselAnuncios() {
  const carrusel = useCarrusel(EJEMPLOS.length)
  const inicioToque = useRef(null)

  function alTeclear(evento) {
    if (evento.key === 'ArrowRight') {
      evento.preventDefault()
      carrusel.siguiente()
    } else if (evento.key === 'ArrowLeft') {
      evento.preventDefault()
      carrusel.anterior()
    }
  }

  // Deslizar con el dedo: más de 40 px hacia un lado cambia de ejemplo.
  function alTocar(evento) {
    inicioToque.current = evento.touches[0].clientX
    carrusel.pausar()
  }

  function alSoltar(evento) {
    const inicio = inicioToque.current
    inicioToque.current = null
    carrusel.reanudar()
    if (inicio === null) return
    const distancia = evento.changedTouches[0].clientX - inicio
    if (distancia < -40) carrusel.siguiente()
    else if (distancia > 40) carrusel.anterior()
  }

  return (
    <section
      className="carrusel"
      aria-roledescription="carrusel"
      aria-label="Ejemplos de anuncios hechos con AdBrand.AI"
      tabIndex={0}
      onKeyDown={alTeclear}
      onMouseEnter={carrusel.pausar}
      onMouseLeave={carrusel.reanudar}
      onFocus={carrusel.pausar}
      onBlur={carrusel.reanudar}
      onTouchStart={alTocar}
      onTouchEnd={alSoltar}
    >
      <div className="carrusel-ventana">
        <ul className="carrusel-pista" style={{ transform: `translateX(-${carrusel.indice * 100}%)` }}>
          {EJEMPLOS.map((ejemplo, posicion) => (
            <li
              key={ejemplo.negocio}
              className="carrusel-item"
              aria-roledescription="ejemplo"
              aria-label={`${posicion + 1} de ${EJEMPLOS.length}: ${ejemplo.negocio}`}
              aria-hidden={posicion !== carrusel.indice}
            >
              <div className="landing-ejemplo" style={ejemplo.colores}>
                <div className="landing-ejemplo-cabecera">
                  <span className="landing-ejemplo-avatar">{ejemplo.iniciales}</span>
                  <span>
                    <strong>{ejemplo.negocio}</strong>
                    <small>{ejemplo.red}</small>
                  </span>
                </div>
                <div className="landing-ejemplo-imagen">
                  <span>{ejemplo.grande}</span>
                  <small>{ejemplo.chico}</small>
                </div>
                <p>{ejemplo.texto}</p>
                <span className="landing-ejemplo-estado">✓ Aprobado</span>
              </div>
            </li>
          ))}
        </ul>
      </div>

      <div className="carrusel-controles">
        <button type="button" className="carrusel-flecha" aria-label="Ejemplo anterior" onClick={carrusel.anterior}>
          <Flecha izquierda />
        </button>
        <div className="carrusel-puntos">
          {EJEMPLOS.map((ejemplo, posicion) => (
            <button
              key={ejemplo.negocio}
              type="button"
              className={posicion === carrusel.indice ? 'carrusel-punto carrusel-punto-activo' : 'carrusel-punto'}
              aria-label={`Ver ejemplo ${posicion + 1}: ${ejemplo.negocio}`}
              aria-current={posicion === carrusel.indice ? 'true' : undefined}
              onClick={() => carrusel.ir(posicion)}
            />
          ))}
        </div>
        <button type="button" className="carrusel-flecha" aria-label="Ejemplo siguiente" onClick={carrusel.siguiente}>
          <Flecha />
        </button>
      </div>
    </section>
  )
}
