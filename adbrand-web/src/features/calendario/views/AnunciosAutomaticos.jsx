// View: anuncios automáticos del calendario. La IA crea el anuncio 5 días antes de cada festivo marcado (y de los
// eventos propios con su casilla) y avisa para revisarlo, aprobarlo y programarlo. Nunca se publica solo.
import { useState } from 'react'
import Aviso from '../../../shared/components/Aviso'
import { useAnunciosAutomaticos } from '../viewmodels/useAnunciosAutomaticos'

const FECHA = new Intl.DateTimeFormat('es-PE', { day: 'numeric', month: 'short' })

// Clave con la que la tarjeta de Inicio deja el festivo cuyo producto hay que elegir al llegar al Calendario.
export const PRODUCTO_PENDIENTE = 'adbrand.productoPendiente'

// Cuántas fechas se muestran abiertas, con su producto; las demás van plegadas.
const PROXIMAS = 4

function fechaCorta(iso) {
  return FECHA.format(new Date(`${iso}T00:00:00`))
}

// Lo que el dueño quiere promocionar en esa fecha: una línea y una foto opcional. Así el anuncio automático es de su
// producto real (sea del rubro que sea) y no una idea general.
function ProductoDeLaFecha({ fecha, guardando, alGuardar, alQuitar, abiertoAlInicio = false }) {
  const [abierto, setAbierto] = useState(abiertoAlInicio)
  const [descripcion, setDescripcion] = useState(fecha.producto?.descripcion ?? '')
  const [archivo, setArchivo] = useState(null)

  if (!abierto) {
    return fecha.producto ? (
      <span className="producto-fecha">
        {fecha.producto.conFoto ? '📷' : '✏️'} {fecha.producto.descripcion}
        <button type="button" className="boton-enlace" onClick={() => setAbierto(true)}>
          Cambiar
        </button>
        <button type="button" className="boton-enlace" onClick={() => alQuitar(fecha.codigo)} disabled={guardando}>
          Quitar
        </button>
      </span>
    ) : (
      <button type="button" className="boton-enlace" onClick={() => setAbierto(true)}>
        + ¿Qué vas a vender este día?
      </button>
    )
  }

  return (
    <form
      className="producto-fecha-form"
      aria-label={`Producto para ${fecha.nombre}`}
      onSubmit={async (evento) => {
        evento.preventDefault()
        if (await alGuardar(fecha.codigo, descripcion, archivo)) setAbierto(false)
      }}
    >
      <input
        value={descripcion}
        maxLength={150}
        required
        placeholder="Ej.: Kit de labiales a S/ 49"
        aria-label="¿Qué vas a vender este día?"
        onChange={(e) => setDescripcion(e.target.value)}
      />
      <input
        type="file"
        accept="image/png,image/jpeg"
        aria-label="Foto del producto (opcional)"
        onChange={(e) => setArchivo(e.target.files?.[0] ?? null)}
      />
      <div className="producto-fecha-acciones">
        <button type="submit" className="boton-primario" disabled={guardando || !descripcion.trim()}>
          Guardar
        </button>
        <button type="button" className="boton-enlace" onClick={() => setAbierto(false)}>
          Cancelar
        </button>
      </div>
    </form>
  )
}

export default function AnunciosAutomaticos() {
  const { preferencia, guardando, aviso, alternar, alternarFestivo, elegirProducto, borrarProducto } =
    useAnunciosAutomaticos()
  // Desde la tarjeta de Inicio ("Sí, prepáralo") se llega con el festivo a preparar: se abre su producto.
  const [pendiente] = useState(() => {
    try {
      const clave = sessionStorage.getItem(PRODUCTO_PENDIENTE)
      sessionStorage.removeItem(PRODUCTO_PENDIENTE)
      return clave
    } catch {
      return null
    }
  })
  if (!preferencia) return null
  const proximas = preferencia.festivos.slice(0, PROXIMAS)
  const resto = preferencia.festivos.slice(PROXIMAS)

  return (
    <section className="tarjeta anuncios-auto" aria-label="Anuncios automáticos">
      <div className="anuncios-auto-cabecera">
        <div>
          <h2>Anuncios listos para tus fechas</h2>
          <p>
            5 días antes de cada fecha, la IA crea tu anuncio con tu marca y te avisa para que lo revises y lo programes.
            Elige el producto de cada fecha para que el anuncio sea de lo que vendes.
          </p>
        </div>
        <label className="interruptor">
          <input
            type="checkbox"
            role="switch"
            checked={preferencia.activo}
            disabled={guardando}
            onChange={alternar}
            aria-label="Prepárame los anuncios de cada fecha especial"
          />
          <span>Prepárame los anuncios de cada fecha especial</span>
        </label>
      </div>
      <p className="aviso-tokens">⚠ Esto gastará tokens de tu plan cada vez que se cree un anuncio.</p>

      {preferencia.activo && (
        <>
          {/* Las fechas que vienen primero, con su producto. Así la lista no abruma ni se pone lenta. */}
          <h3 className="anuncios-auto-subtitulo">Próximas fechas</h3>
          <ul className="anuncios-auto-festivos" aria-label="Próximas fechas">
            {proximas.map((festivo) => (
              <li key={festivo.codigo}>
                <label>
                  <input type="checkbox" checked={festivo.activo} onChange={() => alternarFestivo(festivo.codigo)} />
                  <span>{festivo.nombre}</span>
                  <small>{fechaCorta(festivo.fecha)}</small>
                </label>
                {festivo.activo && (
                  <ProductoDeLaFecha
                    fecha={festivo}
                    guardando={guardando}
                    alGuardar={elegirProducto}
                    alQuitar={borrarProducto}
                    abiertoAlInicio={festivo.codigo === pendiente}
                  />
                )}
              </li>
            ))}
          </ul>
          {resto.length > 0 && (
            <details className="anuncios-auto-todas" open={resto.some((f) => f.codigo === pendiente)}>
              <summary>
                Ver las demás fechas del año ({resto.filter((f) => f.activo).length} de {resto.length} marcadas)
              </summary>
              <ul className="anuncios-auto-chips" aria-label="Demás fechas">
                {resto.map((festivo) => (
                  <li key={festivo.codigo}>
                    <label className={festivo.activo ? 'chip-fecha chip-fecha-activa' : 'chip-fecha'}>
                      <input type="checkbox" checked={festivo.activo} onChange={() => alternarFestivo(festivo.codigo)} />
                      {festivo.nombre} <small>{fechaCorta(festivo.fecha)}</small>
                    </label>
                    {festivo.activo && festivo.codigo === pendiente && (
                      <ProductoDeLaFecha fecha={festivo} guardando={guardando} alGuardar={elegirProducto}
                        alQuitar={borrarProducto} abiertoAlInicio />
                    )}
                  </li>
                ))}
              </ul>
            </details>
          )}
        </>
      )}

      {preferencia.eventos?.length > 0 && (
        <div className="anuncios-auto-eventos">
          <h3>Tus eventos con anuncio sugerido</h3>
          <ul className="anuncios-auto-festivos" aria-label="Eventos">
            {preferencia.eventos.map((evento) => (
              <li key={evento.codigo}>
                <span className="evento-nombre">
                  {evento.nombre} <small>{fechaCorta(evento.fecha)}</small>
                </span>
                <ProductoDeLaFecha fecha={evento} guardando={guardando} alGuardar={elegirProducto} alQuitar={borrarProducto} />
              </li>
            ))}
          </ul>
        </div>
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

      <Aviso mensaje={aviso} como="p" />
    </section>
  )
}
