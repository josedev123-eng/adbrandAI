// ViewModel HU 66: "Video con IA" (plan Premium, 3 al mes). La IA anima la foto del anuncio (tarda 1 a 3 minutos):
// se pide el video, se pregunta cada pocos segundos en qué va y, cuando está listo, se muestra y se descarga.
// Al volver al anuncio se carga el último video que ya se hizo, para verlo sin pedir (ni pagar) otro.
import { useEffect, useRef, useState } from 'react'
import {
  consultarVideoIa,
  descargarVideoIa,
  disponibilidadVideoIa,
  editarVideoIa,
  iniciarVideoIa,
  ultimoVideoIa,
} from '../models/anunciosApi'

export const CADA_CUANTO_MS = 8000

export function useVideoConIa(anuncioId) {
  const [disponibilidad, setDisponibilidad] = useState(null)
  const [video, setVideo] = useState(null) // { id, estado, progreso, usados, limite }
  const [urlVideo, setUrlVideo] = useState(null)
  const [error, setError] = useState(null)
  const [pidiendo, setPidiendo] = useState(false)
  const [editando, setEditando] = useState(false)
  const [aplicando, setAplicando] = useState(false)
  const temporizador = useRef(null)
  const vigente = useRef(true)

  useEffect(() => {
    vigente.current = true
    disponibilidadVideoIa()
      .then((d) => vigente.current && setDisponibilidad(d))
      .catch(() => vigente.current && setDisponibilidad(null))
    ultimoVideoIa(anuncioId)
      .then((ultimo) => {
        if (!vigente.current || !ultimo) return
        // Ya listo: se muestra sin descargarlo otra vez. Creándose: se sigue preguntando en qué va.
        seguir(ultimo, false)
      })
      .catch(() => {})
    return () => {
      vigente.current = false
      clearTimeout(temporizador.current)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [anuncioId])

  useEffect(() => () => urlVideo && URL.revokeObjectURL(urlVideo), [urlVideo])

  function guardar(url) {
    const enlace = document.createElement('a')
    enlace.href = url
    enlace.download = `anuncio-ia-${anuncioId}.mp4`
    enlace.click()
  }

  async function seguir(estado, descargarAlTerminar = true) {
    if (!vigente.current) return
    setVideo(estado)
    setDisponibilidad((d) => (d ? { ...d, usados: estado.usados, disponible: estado.usados < estado.limite } : d))
    if (estado.estado === 'LISTO') {
      try {
        const url = URL.createObjectURL(await descargarVideoIa(estado.id))
        if (!vigente.current) return
        setUrlVideo(url)
        if (descargarAlTerminar) guardar(url)
      } catch (e) {
        setError(e?.message || 'No se pudo descargar el video.')
      }
      return
    }
    if (estado.estado === 'FALLIDO') {
      setError(estado.error || 'La IA no pudo crear el video. No se descontó de tus 3 del mes.')
      return
    }
    temporizador.current = setTimeout(async () => {
      try {
        await seguir(await consultarVideoIa(estado.id), true)
      } catch (e) {
        setError(e?.message || 'Perdimos la conexión mientras se creaba tu video.')
      }
    }, CADA_CUANTO_MS)
  }

  async function crear() {
    setError(null)
    setPidiendo(true)
    try {
      await seguir(await iniciarVideoIa(anuncioId), true)
    } catch (e) {
      setError(e?.message || 'No se pudo pedir el video con IA.')
    } finally {
      setPidiendo(false)
    }
  }

  // Editar el video (gratis): se rehace con otro titular, texto, logo, eslogan o posición, y se muestra el nuevo.
  async function aplicarEdicion(cambios) {
    setError(null)
    setAplicando(true)
    try {
      const estado = await editarVideoIa(video.id, cambios)
      const url = URL.createObjectURL(await descargarVideoIa(estado.id))
      if (!vigente.current) return
      setVideo(estado)
      setUrlVideo(url)
      setEditando(false)
    } catch (e) {
      setError(e?.message || 'No se pudo editar el video.')
    } finally {
      setAplicando(false)
    }
  }

  const creando = pidiendo || video?.estado === 'CREANDO'
  return {
    disponibilidad,
    video,
    urlVideo,
    creando,
    error,
    crear,
    descargar: () => urlVideo && guardar(urlVideo),
    editando,
    aplicando,
    abrirEdicion: () => setEditando(true),
    cerrarEdicion: () => setEditando(false),
    aplicarEdicion,
  }
}
