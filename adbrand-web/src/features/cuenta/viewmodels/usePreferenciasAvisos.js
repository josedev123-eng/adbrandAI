// ViewModel: "Avisos" en Mi cuenta. Las mismas casillas que la app móvil: lo que se cambia aquí vale para el push del
// celular y para los correos (y se ve igual en la app). Al tocar una casilla se ve al instante y se guarda por detrás.
import { useEffect, useState } from 'react'
import { cambiarPreferenciaAviso, obtenerPreferenciasAvisos } from '../models/preferenciasAvisosApi'

export const OPCIONES_AVISOS = [
  {
    campo: 'campanas',
    titulo: 'Calendario y anuncios automáticos',
    detalle: 'Recordatorios de campañas, "Hoy toca publicar" y cuando la IA deja listo un anuncio para tus fechas.',
  },
  {
    campo: 'suscripciones',
    titulo: 'Vencimiento de tu plan',
    detalle: 'Unos días antes de que venza o se renueve tu suscripción.',
  },
  {
    campo: 'novedades',
    titulo: 'Novedades de AdBrand',
    detalle: 'Ideas, mejoras y consejos para sacar más partido a la IA.',
  },
]

export function usePreferenciasAvisos() {
  const [preferencias, setPreferencias] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    let vigente = true
    obtenerPreferenciasAvisos()
      .then((datos) => vigente && setPreferencias(datos))
      .catch((e) => vigente && setError(e?.message || 'No se pudieron cargar tus avisos.'))
    return () => {
      vigente = false
    }
  }, [])

  async function alternar(campo) {
    if (!preferencias) return
    const anterior = preferencias
    const valor = !preferencias[campo]
    setError(null)
    setPreferencias({ ...preferencias, [campo]: valor })
    try {
      setPreferencias(await cambiarPreferenciaAviso(campo, valor))
    } catch (e) {
      setPreferencias(anterior)
      setError(e?.message || 'No se pudo guardar el cambio.')
    }
  }

  return { preferencias, error, alternar }
}
