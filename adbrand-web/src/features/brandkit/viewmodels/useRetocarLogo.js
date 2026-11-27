// ViewModel: editar el logo con instrucciones cortas, igual que los retoques de anuncios.
// La IA devuelve una versión nueva; solo se guarda si la empresa dice "Usar esta versión".
import { useEffect, useState } from 'react'
import { retocarLogo } from '../models/brandkitApi'
import { guardarMemoria, leerMemoria } from '../../../shared/services/memoriaPantallas'

export const MAXIMO_INSTRUCCION = 300

export function useRetocarLogo(kitId) {
  // La versión retocada (cuesta un retoque) se recuerda por kit hasta que se use o se descarte: si el dueño va a
  // otra ventana y vuelve, la encuentra; y si salió mientras la IA trabajaba, se sigue esperando ese mismo pedido.
  const memoria = `logo-retocado-${kitId}`
  const [previo] = useState(() => leerMemoria(memoria))
  const [instruccion, setInstruccion] = useState('')
  const [retocando, setRetocando] = useState(Boolean(previo?.promesa))
  const [version, setVersion] = useState(previo?.version ?? null)
  const [restantes, setRestantes] = useState(previo?.restantes ?? null)
  const [error, setError] = useState(null)

  useEffect(() => {
    guardarMemoria(memoria, { version, restantes })
  }, [memoria, version, restantes])

  useEffect(() => {
    if (!previo?.promesa) return undefined
    let activo = true
    previo.promesa
      .then((respuesta) => {
        if (!activo) return
        setVersion(respuesta.imagen)
        setRestantes(respuesta.retoquesRestantes ?? null)
      })
      .catch((e) => activo && setError(e?.message || 'No se pudo editar el logo. Inténtalo de nuevo.'))
      .finally(() => activo && setRetocando(false))
    return () => {
      activo = false
    }
    // Solo al abrir la pantalla.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  function cambiarInstruccion(valor) {
    setInstruccion(valor)
    setError(null)
  }

  async function retocar() {
    const texto = instruccion.trim()
    if (!texto) {
      setError('Escribe qué quieres cambiar del logo.')
      return
    }
    setError(null)
    setRetocando(true)
    try {
      const promesa = retocarLogo(kitId, texto)
      guardarMemoria(memoria, { promesa })
      promesa.then(
        (respuesta) => guardarMemoria(memoria, { promesa: null, version: respuesta.imagen, restantes: respuesta.retoquesRestantes ?? null }),
        () => guardarMemoria(memoria, { promesa: null }),
      )
      const respuesta = await promesa
      setVersion(respuesta.imagen)
      setRestantes(respuesta.retoquesRestantes ?? null)
    } catch (e) {
      setError(e?.message || 'No se pudo editar el logo. Inténtalo de nuevo.')
    } finally {
      setRetocando(false)
    }
  }

  // Después de usarla o descartarla, se vuelve a empezar.
  function limpiar() {
    setVersion(null)
    setInstruccion('')
  }

  return { instruccion, cambiarInstruccion, retocando, version, restantes, error, retocar, limpiar }
}
