// ViewModel (demo): "Simular un día" en el calendario. Se elige un día y se crean los anuncios automáticos como si
// hoy fuera esa fecha. Solo se muestra en desarrollo (gasta tokens del plan como un anuncio real).
import { useState } from 'react'
import { simularFecha } from '../models/anunciosAutomaticosApi'

export function useSimularFecha() {
  const [activo, setActivo] = useState(false)
  const [simulando, setSimulando] = useState(false)
  const [aviso, setAviso] = useState(null)
  // Cambia cada vez que se simula: así la tarjeta de anuncios automáticos vuelve a cargar los "Listos para revisar".
  const [version, setVersion] = useState(0)

  function alternar() {
    setActivo((actual) => !actual)
    setAviso(null)
  }

  async function simular(fecha) {
    setSimulando(true)
    setAviso(null)
    try {
      const { creados } = await simularFecha(fecha)
      setVersion((v) => v + 1)
      setAviso({
        tipo: creados > 0 ? 'exito' : 'info',
        texto:
          creados > 0
            ? `Listo: se ${creados === 1 ? 'creó 1 anuncio' : `crearon ${creados} anuncios`}. Los encuentras en Mis anuncios.`
            : 'No hay festivos ni eventos marcados en los 5 días siguientes a ese día.',
      })
      setActivo(false)
    } catch (e) {
      setAviso({ tipo: 'error', texto: e?.message || 'No se pudo simular el día.' })
    } finally {
      setSimulando(false)
    }
  }

  return { activo, simulando, aviso, version, alternar, simular }
}
