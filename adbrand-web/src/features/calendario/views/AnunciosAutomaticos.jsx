// View: anuncios automáticos del calendario. La IA crea el anuncio 5 días antes de cada festivo marcado (y de los
// eventos propios con su casilla) y avisa para revisarlo, aprobarlo y programarlo. Nunca se publica solo.
import { useState } from 'react'
import Aviso from '../../../shared/components/Aviso'
import { useAnunciosAutomaticos } from '../viewmodels/useAnunciosAutomaticos'

const FECHA = new Intl.DateTimeFormat('es-PE', { day: 'numeric', month: 'short' })

function fechaCorta(iso) {
  return FECHA.format(new Date(`${iso}T00:00:00`))
}

export default function AnunciosAutomaticos() {
  const { preferencia, guardando, simulando, aviso, alternar, alternarFestivo, simular } = useAnunciosAutomaticos()
  const [fechaSimulada, setFechaSimulada] = useState('')
  if (!preferencia) return null

  return (
    <section className="tarjeta anuncios-auto" aria-label="Anuncios automáticos">
      <div className="anuncios-auto-cabecera">
        <div>
          <h2>Anuncios automáticos</h2>
          <p>5 días antes de cada fecha, la IA crea tu anuncio con tu marca y te avisa para que lo revises y lo programes.</p>
        </div>
        <label className="interruptor">
          <input
            type="checkbox"
            role="switch"
            checked={preferencia.activo}
            disabled={guardando}
            onChange={alternar}
            aria-label="Anuncios automáticos"
          />
          <span>{preferencia.activo ? 'Encendido' : 'Apagado'}</span>
        </label>
      </div>
      <p className="aviso-tokens">⚠ Esto gastará tokens de tu plan cada vez que se cree un anuncio.</p>

      {preferencia.activo && (
        <ul className="anuncios-auto-festivos" aria-label="Festivos">
          {preferencia.festivos.map((festivo) => (
            <li key={festivo.codigo}>
              <label>
                <input
                  type="checkbox"
                  checked={festivo.activo}
                  disabled={guardando}
                  onChange={() => alternarFestivo(festivo.codigo)}
                />
                <span>{festivo.nombre}</span>
                <small>{fechaCorta(festivo.fecha)}</small>
              </label>
            </li>
          ))}
        </ul>
      )}

      {preferencia.listos?.length > 0 && (
        <div className="anuncios-auto-listos">
          <h3>Listos para revisar</h3>
          <ul>
            {preferencia.listos.map((listo) => (
              <li key={listo.id}>
                ✨ {listo.nombre} · {fechaCorta(listo.fecha)} <small>(en Mis anuncios)</small>
              </li>
            ))}
          </ul>
        </div>
      )}

      {/* Para la demo: crea ya los anuncios como si hoy fuera esa fecha (solo en desarrollo). */}
      {import.meta.env.DEV && (
        <div className="anuncios-auto-simular">
          <label className="campo">
            <span>Simular fecha (demo)</span>
            <input type="date" value={fechaSimulada} onChange={(e) => setFechaSimulada(e.target.value)} />
          </label>
          <button
            type="button"
            className="boton-secundario"
            disabled={!fechaSimulada || simulando}
            onClick={() => simular(fechaSimulada)}
          >
            {simulando ? 'Creando anuncios…' : 'Simular'}
          </button>
        </div>
      )}
      <Aviso mensaje={aviso} como="p" />
    </section>
  )
}
