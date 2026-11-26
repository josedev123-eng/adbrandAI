// ViewModel: anuncios automáticos. Apagados por defecto; al encenderlos, todos los festivos quedan activos y el
// dueño desmarca los que no quiera. Cada anuncio creado gasta tokens de su plan (se avisa en amarillo).
import { useEffect, useState } from 'react'
import { guardarAnunciosAutomaticos, obtenerAnunciosAutomaticos, simularFecha } from '../models/anunciosAutomaticosApi'

export function useAnunciosAutomaticos() {
  const [preferencia, setPreferencia] = useState(null)
  const [guardando, setGuardando] = useState(false)
  const [simulando, setSimulando] = useState(false)
  const [aviso, setAviso] = useState(null)

  useEffect(() => {
    let vigente = true
    obtenerAnunciosAutomaticos()
      .then((datos) => vigente && setPreferencia(datos))
      .catch(() => vigente && setPreferencia(null))
    return () => {
      vigente = false
    }
  }, [])

  const excluidos = (lista) => lista.filter((f) => !f.activo).map((f) => f.codigo)

  async function guardar(activo, festivosExcluidos) {
    setGuardando(true)
    setAviso(null)
    try {
      setPreferencia(await guardarAnunciosAutomaticos(activo, festivosExcluidos))
    } catch (e) {
      setAviso({ tipo: 'error', texto: e?.message || 'No se pudo guardar.' })
    } finally {
      setGuardando(false)
    }
  }

  // Encender activa todos los festivos (se limpian los desmarcados); apagar los deja como estaban.
  function alternar() {
    if (!preferencia) return
    const encender = !preferencia.activo
    guardar(encender, encender ? [] : excluidos(preferencia.festivos))
  }

  function alternarFestivo(codigo) {
    if (!preferencia) return
    const lista = preferencia.festivos.map((f) => (f.codigo === codigo ? { ...f, activo: !f.activo } : f))
    guardar(true, excluidos(lista))
  }

  async function simular(fecha) {
    setSimulando(true)
    setAviso(null)
    try {
      const { creados } = await simularFecha(fecha)
      setPreferencia(await obtenerAnunciosAutomaticos())
      setAviso({
        tipo: creados > 0 ? 'exito' : 'info',
        texto:
          creados > 0
            ? `Listo: se ${creados === 1 ? 'creó 1 anuncio' : `crearon ${creados} anuncios`}. Los encuentras en Mis anuncios.`
            : 'No hay festivos ni eventos marcados en los 5 días siguientes a esa fecha.',
      })
    } catch (e) {
      setAviso({ tipo: 'error', texto: e?.message || 'No se pudo simular la fecha.' })
    } finally {
      setSimulando(false)
    }
  }

  return { preferencia, guardando, simulando, aviso, alternar, alternarFestivo, simular }
}
