// ViewModel: anuncios automáticos. Apagados por defecto; al encenderlos, todos los festivos quedan activos y el
// dueño desmarca los que no quiera. Cada anuncio creado gasta tokens de su plan (se avisa en amarillo).
import { leerImagen } from '../../../shared/services/leerImagen'
import { useEffect, useRef, useState } from 'react'
import {
  guardarAnunciosAutomaticos,
  guardarProducto,
  obtenerAnunciosAutomaticos,
  marcarEvento,
  quitarProducto,
} from '../models/anunciosAutomaticosApi'

// Solo imágenes JPG o PNG. Hasta 3 fotos por fecha.
export const TIPOS_FOTO = ['image/jpeg', 'image/png']
export const MAXIMO_FOTOS = 3
const TAMANO_MAXIMO_FOTO = 5 * 1024 * 1024

export function useAnunciosAutomaticos() {
  const [preferencia, setPreferencia] = useState(null)
  const [guardando, setGuardando] = useState(false)
  const [aviso, setAviso] = useState(null)
  // Cada cambio de casilla lleva un número: solo la respuesta del último se usa (si marca varias seguidas, no "salta").
  const ultimoCambio = useRef(0)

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

  // Marcar o desmarcar una fecha se ve al instante; se guarda por detrás sin bloquear la lista.
  async function alternarFestivo(codigo) {
    if (!preferencia) return
    const lista = preferencia.festivos.map((f) => (f.codigo === codigo ? { ...f, activo: !f.activo } : f))
    setPreferencia((actual) => ({ ...actual, festivos: lista }))
    const numero = ++ultimoCambio.current
    try {
      const guardada = await guardarAnunciosAutomaticos(true, excluidos(lista))
      if (numero === ultimoCambio.current) setPreferencia(guardada)
    } catch (e) {
      if (numero === ultimoCambio.current) {
        setAviso({ tipo: 'error', texto: e?.message || 'No se pudo guardar.' })
        setPreferencia(await obtenerAnunciosAutomaticos().catch(() => preferencia))
      }
    }
  }

  // El producto a promocionar en una fecha. "archivos": hasta 3 fotos (opcionales; JPG o PNG de hasta 5 MB).
  async function elegirProducto(clave, descripcion, archivos = []) {
    const lista = (Array.isArray(archivos) ? archivos : [archivos]).filter(Boolean)
    if (lista.length > MAXIMO_FOTOS) {
      setAviso({ tipo: 'error', texto: `Puedes subir hasta ${MAXIMO_FOTOS} fotos.` })
      return false
    }
    if (lista.some((archivo) => !TIPOS_FOTO.includes(archivo.type))) {
      setAviso({ tipo: 'error', texto: 'Solo se aceptan imágenes JPG o PNG.' })
      return false
    }
    if (lista.some((archivo) => archivo.size > TAMANO_MAXIMO_FOTO)) {
      setAviso({ tipo: 'error', texto: 'Cada foto puede pesar hasta 5 MB.' })
      return false
    }
    setGuardando(true)
    setAviso(null)
    try {
      const fotos = await Promise.all(lista.map(leerImagen))
      setPreferencia(await guardarProducto(clave, descripcion, fotos))
      return true
    } catch (e) {
      setAviso({ tipo: 'error', texto: e?.message || 'No se pudo guardar el producto.' })
      return false
    } finally {
      setGuardando(false)
    }
  }

  // "CAMPANA_12": marca o desmarca el anuncio sugerido del evento 12. Se ve al instante y se guarda por detrás.
  async function alternarEvento(codigo) {
    const id = Number(String(codigo).replace('CAMPANA_', ''))
    const evento = preferencia?.eventos?.find((e) => e.codigo === codigo)
    if (!id || !evento) return
    const activo = !evento.activo
    setPreferencia((actual) => ({
      ...actual,
      eventos: actual.eventos.map((e) => (e.codigo === codigo ? { ...e, activo } : e)),
    }))
    try {
      setPreferencia(await marcarEvento(id, activo))
    } catch (e) {
      setAviso({ tipo: 'error', texto: e?.message || 'No se pudo guardar el evento.' })
      setPreferencia(await obtenerAnunciosAutomaticos().catch(() => preferencia))
    }
  }

  async function borrarProducto(clave) {
    setGuardando(true)
    try {
      setPreferencia(await quitarProducto(clave))
    } catch (e) {
      setAviso({ tipo: 'error', texto: e?.message || 'No se pudo quitar el producto.' })
    } finally {
      setGuardando(false)
    }
  }

  return { preferencia, guardando, aviso, alternar, alternarFestivo, elegirProducto, borrarProducto, alternarEvento }
}
