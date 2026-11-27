// View: anuncios automáticos del calendario. La IA crea el anuncio 5 días antes de cada festivo marcado (y de los
// eventos propios con su casilla) y avisa para revisarlo, aprobarlo y programarlo. Nunca se publica solo.
import { useState } from 'react'
import Aviso from '../../../shared/components/Aviso'
import { MAXIMO_FOTOS, TIPOS_FOTO, useAnunciosAutomaticos } from '../viewmodels/useAnunciosAutomaticos'

const FECHA = new Intl.DateTimeFormat('es-PE', { day: 'numeric', month: 'short' })

// Clave con la que la tarjeta de Inicio deja el festivo cuyo producto hay que elegir al llegar al Calendario.
export const PRODUCTO_PENDIENTE = 'adbrand.productoPendiente'

// Cuántas fechas se muestran abiertas, con su producto; las demás van plegadas.
const PROXIMAS = 4

function fechaCorta(iso) {
  return FECHA.format(new Date(`${iso}T00:00:00`))
}

// Lo que el dueño quiere promocionar en esa fecha: una línea y una foto opcional. Así el anuncio automático es de su
// producto real (sea del rubro que sea) y no una idea general. Solo uno abierto a la vez: lo controla la lista.
function ProductoDeLaFecha({ fecha, guardando, abierto, alAbrir, alCerrar, alGuardar, alQuitar }) {
  const [descripcion, setDescripcion] = useState(fecha.producto?.descripcion ?? '')
  // Hasta 3 fotos, cada una con su vista previa ({ archivo, url }).
  const [fotos, setFotos] = useState([])
  const [avisoFotos, setAvisoFotos] = useState(null)

  function agregarFotos(lista) {
    const elegidas = [...(lista ?? [])]
    const soloImagenes = elegidas.filter((archivo) => TIPOS_FOTO.includes(archivo.type))
    const libres = MAXIMO_FOTOS - fotos.length
    setAvisoFotos(
      soloImagenes.length < elegidas.length
        ? 'Solo se aceptan imágenes JPG o PNG.'
        : soloImagenes.length > libres
          ? `Puedes subir hasta ${MAXIMO_FOTOS} fotos.`
          : null,
    )
    const nuevas = soloImagenes.slice(0, Math.max(0, libres)).map((archivo) => ({ archivo, url: URL.createObjectURL(archivo) }))
    setFotos((actuales) => [...actuales, ...nuevas])
  }

  function quitarFoto(indice) {
    setFotos((actuales) => {
      URL.revokeObjectURL(actuales[indice]?.url)
      return actuales.filter((_, i) => i !== indice)
    })
    setAvisoFotos(null)
  }

  if (!abierto) {
    return fecha.producto ? (
      <span className="producto-fecha">
        {fecha.producto.conFoto ? `📷${fecha.producto.fotos > 1 ? ` ${fecha.producto.fotos}` : ''}` : '✏️'} {fecha.producto.descripcion}
        <button type="button" className="boton-enlace" onClick={alAbrir}>
          Cambiar
        </button>
        <button type="button" className="boton-enlace" onClick={() => alQuitar(fecha.codigo)} disabled={guardando}>
          Quitar
        </button>
      </span>
    ) : (
      <button type="button" className="boton-enlace" onClick={alAbrir}>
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
        if (await alGuardar(fecha.codigo, descripcion, fotos.map((foto) => foto.archivo))) alCerrar()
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
      {/* Hasta 3 fotos del producto (solo imágenes). Cada opción del anuncio usa una distinta. */}
      {fotos.length > 0 && (
        <ul className="producto-fecha-fotos" aria-label="Fotos elegidas">
          {fotos.map((foto, indice) => (
            <li key={foto.url}>
              <img src={foto.url} alt={`Foto ${indice + 1}`} />
              <button type="button" onClick={() => quitarFoto(indice)} aria-label={`Quitar la foto ${indice + 1}`}>
                ×
              </button>
            </li>
          ))}
        </ul>
      )}
      {fotos.length < MAXIMO_FOTOS && (
        <label className="producto-fecha-foto">
          <input
            type="file"
            multiple
            accept="image/png,image/jpeg"
            aria-label="Fotos del producto (opcional)"
            onChange={(e) => {
              agregarFotos(e.target.files)
              e.target.value = ''
            }}
          />
          <span aria-hidden="true">📷</span>
          <span>{fotos.length === 0 ? 'Subir fotos' : 'Agregar otra foto'}</span>
        </label>
      )}
      <small className={avisoFotos ? 'campo-error' : 'producto-fecha-ayuda'}>
        {avisoFotos ?? `Hasta ${MAXIMO_FOTOS} fotos (JPG o PNG), máx. 5 MB cada una. Opcional.`}
      </small>
      <div className="producto-fecha-acciones">
        <button type="submit" className="boton-primario" disabled={guardando || !descripcion.trim()}>
          Guardar
        </button>
        <button type="button" className="boton-enlace" onClick={alCerrar}>
          Cancelar
        </button>
      </div>
    </form>
  )
}

export default function AnunciosAutomaticos() {
  const { preferencia, guardando, aviso, alternar, alternarFestivo, elegirProducto, borrarProducto, alternarEvento } =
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
  // La fecha cuyo producto se está escribiendo (solo una a la vez). Desde Inicio llega la que hay que preparar.
  const [abiertoCodigo, setAbiertoCodigo] = useState(pendiente)
  if (!preferencia) return null
  // Props para el formulario de una fecha: al abrir uno se cierra el que estaba abierto.
  const formulario = (fecha) => ({
    fecha,
    guardando,
    abierto: abiertoCodigo === fecha.codigo,
    alAbrir: () => setAbiertoCodigo(fecha.codigo),
    alCerrar: () => setAbiertoCodigo(null),
    alGuardar: elegirProducto,
    alQuitar: borrarProducto,
  })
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
                {festivo.activo && <ProductoDeLaFecha {...formulario(festivo)} />}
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
                    {festivo.activo && abiertoCodigo !== festivo.codigo && (
                      <button type="button" className="boton-enlace chip-producto" onClick={() => setAbiertoCodigo(festivo.codigo)}
                        aria-label={`¿Qué vas a vender en ${festivo.nombre}?`}>
                        {festivo.producto ? `✏️ ${festivo.producto.descripcion}` : '+ ¿Qué vendes?'}
                      </button>
                    )}
                    {festivo.activo && abiertoCodigo === festivo.codigo && <ProductoDeLaFecha {...formulario(festivo)} />}
                  </li>
                ))}
              </ul>
            </details>
          )}
        </>
      )}

      {preferencia.eventos?.length > 0 && (
        <div className="anuncios-auto-eventos">
          <h3>Tus eventos</h3>
          {/* Cada evento tiene su casilla (viene desmarcada); solo se crean con el interruptor de arriba encendido. */}
          {!preferencia.activo && (
            <p className="anuncios-auto-nota">En pausa: enciende "Prepárame los anuncios" para que se creen.</p>
          )}
          <ul className="anuncios-auto-festivos" aria-label="Eventos">
            {preferencia.eventos.map((evento) => (
              <li key={evento.codigo}>
                <label>
                  <input
                    type="checkbox"
                    checked={evento.activo}
                    onChange={() => alternarEvento(evento.codigo)}
                    aria-label={`Crear anuncio sugerido para ${evento.nombre}`}
                  />
                  <span>{evento.nombre}</span>
                  <small>{fechaCorta(evento.fecha)}</small>
                </label>
                {evento.activo && <ProductoDeLaFecha {...formulario(evento)} />}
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
