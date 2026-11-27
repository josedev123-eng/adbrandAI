// View: la campanita 🔔 de la barra superior, con los avisos de la empresa (los mismos que llegan al celular y,
// si son importantes, por correo).
import { useEffect, useRef } from 'react'
import { useAvisos } from '../viewmodels/useAvisos'
import './CampanaAvisos.css'

const CUANDO = new Intl.DateTimeFormat('es-PE', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })

const ICONOS = {
  ANUNCIO_SUGERIDO: '✨',
  CAMPANA: '📅',
  SUSCRIPCION: '⏳',
  TOKENS: '⚡',
  PAGO: '✅',
  MODERACION: '🛡️',
  CUENTA: '⚠️',
}

export default function CampanaAvisos({ pantalla, irA }) {
  const { avisos, sinLeer, abierta, alternar, cerrar, abrirAviso, leerTodos } = useAvisos(pantalla, irA)
  const contenedor = useRef(null)

  // Se cierra al hacer clic afuera o con Escape.
  useEffect(() => {
    if (!abierta) return undefined
    const alClic = (evento) => {
      if (contenedor.current && !contenedor.current.contains(evento.target)) cerrar()
    }
    const alTecla = (evento) => evento.key === 'Escape' && cerrar()
    document.addEventListener('mousedown', alClic)
    document.addEventListener('keydown', alTecla)
    return () => {
      document.removeEventListener('mousedown', alClic)
      document.removeEventListener('keydown', alTecla)
    }
  }, [abierta, cerrar])

  return (
    <div className="campana-avisos" ref={contenedor}>
      <button
        type="button"
        className="campana-boton"
        onClick={alternar}
        aria-expanded={abierta}
        aria-label={sinLeer > 0 ? `Avisos: ${sinLeer} sin leer` : 'Avisos'}
      >
        <span aria-hidden="true">🔔</span>
        {sinLeer > 0 && <span className="campana-contador">{sinLeer > 9 ? '9+' : sinLeer}</span>}
      </button>
      {abierta && (
        <div className="campana-panel" role="dialog" aria-label="Tus avisos">
          <div className="campana-cabecera">
            <strong>Avisos</strong>
            {sinLeer > 0 && (
              <button type="button" className="boton-enlace" onClick={leerTodos}>
                Marcar todos como leídos
              </button>
            )}
          </div>
          {avisos.length === 0 ? (
            <p className="campana-vacia">No tienes avisos todavía.</p>
          ) : (
            <ul className="campana-lista">
              {avisos.map((aviso) => (
                <li key={aviso.id}>
                  <button
                    type="button"
                    className={aviso.leido ? 'campana-aviso' : 'campana-aviso campana-aviso-nuevo'}
                    onClick={() => abrirAviso(aviso)}
                  >
                    <span className="campana-icono" aria-hidden="true">
                      {ICONOS[aviso.tipo] ?? '🔔'}
                    </span>
                    <span className="campana-texto">
                      <strong>{aviso.titulo}</strong>
                      <span>{aviso.cuerpo}</span>
                      {aviso.fecha && <small>{CUANDO.format(new Date(aviso.fecha))}</small>}
                    </span>
                  </button>
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </div>
  )
}
