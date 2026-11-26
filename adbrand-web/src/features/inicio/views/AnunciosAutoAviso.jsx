// Para que el dueño descubra los anuncios automáticos (solo si los tiene apagados):
// 1) antes de una fecha grande: "Se acerca Navidad. ¿Quieres que la IA te prepare el anuncio?";
// 2) si no hay fecha cerca: la tarjeta "Nuevo: anuncios listos para tus fechas".
// "Sí" enciende el piloto automático (todos los festivos marcados) y lleva al Calendario para elegir el producto.
// Ninguna de las dos gasta tokens hasta que el dueño dice que sí.
import { useEffect, useState } from 'react'
import { cerrarAviso, guardarAnunciosAutomaticos, obtenerSugerencia } from '../../calendario/models/anunciosAutomaticosApi'
import { PRODUCTO_PENDIENTE } from '../../calendario/views/AnunciosAutomaticos'

const FECHA = new Intl.DateTimeFormat('es-PE', { day: 'numeric', month: 'long' })

function diasHasta(iso) {
  const hoy = new Date()
  hoy.setHours(0, 0, 0, 0)
  return Math.round((new Date(`${iso}T00:00:00`) - hoy) / 86_400_000)
}

export default function AnunciosAutoAviso({ alAbrirCalendario }) {
  const [sugerencia, setSugerencia] = useState(null)

  useEffect(() => {
    let vigente = true
    obtenerSugerencia()
      .then((datos) => vigente && setSugerencia(datos))
      .catch(() => {})
    return () => {
      vigente = false
    }
  }, [])

  if (!sugerencia) return null
  const fecha = sugerencia.proximaFecha

  // "Sí, prepáralo": enciende la función y lleva al Calendario con el festivo listo para elegir el producto.
  async function activar(codigo) {
    setSugerencia(null)
    if (codigo) {
      try {
        sessionStorage.setItem(PRODUCTO_PENDIENTE, codigo)
      } catch {
        // Sin almacenamiento igual se enciende; solo no se abre el producto solo.
      }
    }
    try {
      await guardarAnunciosAutomaticos(true, [])
    } finally {
      alAbrirCalendario?.()
    }
  }

  function cerrar(aviso) {
    setSugerencia(null)
    cerrarAviso(aviso).catch(() => {})
  }

  if (fecha) {
    const clave = `${fecha.codigo}-${fecha.fecha.slice(0, 4)}`
    const dias = diasHasta(fecha.fecha)
    return (
      <section className="tarjeta inicio-auto inicio-auto-fecha" aria-label="Se acerca una fecha">
        <span className="inicio-auto-emoji" aria-hidden="true">
          🎁
        </span>
        <div>
          <h2>
            {dias <= 0 ? `Hoy es ${fecha.nombre}` : `Faltan ${dias} ${dias === 1 ? 'día' : 'días'} para ${fecha.nombre}`}.
            ¿Quieres que preparemos tu anuncio?
          </h2>
          <p>
            El {FECHA.format(new Date(`${fecha.fecha}T00:00:00`))}. La IA lo prepara con tu marca y el producto que elijas, y te
            avisamos cuando esté listo para revisarlo.
          </p>
          <small className="aviso-tokens">⚠ Esto gastará tokens de tu plan.</small>
        </div>
        <div className="inicio-auto-acciones">
          <button type="button" className="boton-ia" onClick={() => activar(fecha.codigo)}>
            Sí, prepáralo
          </button>
          <button type="button" className="boton-enlace" onClick={() => cerrar(clave)}>
            Ahora no
          </button>
        </div>
      </section>
    )
  }

  if (!sugerencia.nuevo) return null
  return (
    <section className="tarjeta inicio-auto" aria-label="Nuevo: anuncios listos para tus fechas">
      <span className="inicio-auto-emoji" aria-hidden="true">
        ✨
      </span>
      <div>
        <span className="inicio-auto-nuevo">NUEVO</span>
        <h2>Anuncios listos para tus fechas</h2>
        <p>
          Activa el piloto automático y la IA te crea los anuncios de Navidad, Día de la Madre y tus fechas especiales, 5 días
          antes, con tu marca. Tú solo los revisas y los programas.
        </p>
      </div>
      <div className="inicio-auto-acciones">
        <button type="button" className="boton-ia" onClick={() => activar(null)}>
          Activar
        </button>
        <button type="button" className="boton-secundario" onClick={() => alAbrirCalendario?.()}>
          Ver cómo funciona
        </button>
        <button type="button" className="boton-enlace" onClick={() => cerrar('NUEVO')}>
          Cerrar
        </button>
      </div>
    </section>
  )
}
