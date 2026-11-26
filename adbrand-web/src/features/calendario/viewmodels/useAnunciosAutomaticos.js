// ViewModel: anuncios automáticos. Apagados por defecto; al encenderlos, todos los festivos quedan activos y el
// dueño desmarca los que no quiera. Cada anuncio creado gasta tokens de su plan (se avisa en amarillo).
import { useEffect, useState } from 'react'
import {
  guardarAnunciosAutomaticos,
  guardarProducto,
  obtenerAnunciosAutomaticos,
  quitarProducto,
  simularFecha,
} from '../models/anunciosAutomaticosApi'

const TIPOS_FOTO = ['image/jpeg', 'image/png']
const TAMANO_MAXIMO_FOTO = 5 * 1024 * 1024

function leerFoto(archivo) {
  return new Promise((resolver, rechazar) => {
    const lector = new FileReader()
    lector.onload = () => resolver(String(lector.result))
    lector.onerror = () => rechazar(lector.error)
    lector.readAsDataURL(archivo)
  })
}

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

  // El producto a promocionar en una fecha. "archivo" es la foto (opcional, JPG o PNG de hasta 5 MB).
  async function elegirProducto(clave, descripcion, archivo) {
    if (archivo && !TIPOS_FOTO.includes(archivo.type)) {
      setAviso({ tipo: 'error', texto: 'La foto debe ser JPG o PNG.' })
      return false
    }
    if (archivo && archivo.size > TAMANO_MAXIMO_FOTO) {
      setAviso({ tipo: 'error', texto: 'La foto puede pesar hasta 5 MB.' })
      return false
    }
    setGuardando(true)
    setAviso(null)
    try {
      const foto = archivo ? await leerFoto(archivo) : null
      setPreferencia(await guardarProducto(clave, descripcion, foto))
      return true
    } catch (e) {
      setAviso({ tipo: 'error', texto: e?.message || 'No se pudo guardar el producto.' })
      return false
    } finally {
      setGuardando(false)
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

  return { preferencia, guardando, simulando, aviso, alternar, alternarFestivo, elegirProducto, borrarProducto, simular }
}
