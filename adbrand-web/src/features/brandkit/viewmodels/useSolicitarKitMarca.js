// ViewModel: estado del formulario, validaciones y envío (HU-11).
import { useEffect, useState } from 'react'
import {
  activarKitMarca,
  generarKitMarca,
  listarKitsMarca,
  obtenerKitMarca,
  pedirOtraVersionKit,
  ESTILOS_VISUALES,
} from '../models/brandkitApi'
import { obtenerPerfil } from '../../negocio/models/perfilNegocioApi'
import { guardarKitEnCurso, leerKitEnCurso } from '../models/kitEnCurso'

const FORMULARIO_VACIO = {
  nombreNegocio: '',
  sector: '',
  paletaSugerida: '',
  valoresEslogan: '',
  estiloVisual: '',
  // Identidad de marca (V70).
  sentimiento: '',
  diferencial: '',
  eslogan: '',
}

function validar(formulario) {
  const errores = {}
  if (!formulario.nombreNegocio.trim()) errores.nombreNegocio = 'Ingresa el nombre del negocio.'
  if (!formulario.sector.trim()) errores.sector = 'Ingresa el sector/rubro.'
  if (!formulario.estiloVisual) errores.estiloVisual = 'Selecciona un estilo visual.'
  return errores
}

export function useSolicitarKitMarca() {
  // Lo que había al salir de la pantalla (formulario, kit creado o el pedido que sigue en curso).
  const [previo] = useState(leerKitEnCurso)
  const [formulario, setFormulario] = useState(previo?.formulario ?? FORMULARIO_VACIO)
  const [errores, setErrores] = useState({})
  const [kit, setKit] = useState(previo?.kit ?? null)
  const [mostrarResultado, setMostrarResultado] = useState(Boolean(previo?.kit))
  const [aviso, setAviso] = useState(null)
  const [generando, setGenerando] = useState(Boolean(previo?.promesa))
  // HU-32: kits ya guardados de la empresa y si se está editando el kit abierto.
  const [kitsGuardados, setKitsGuardados] = useState([])

  // Se guarda lo escrito para encontrarlo igual al volver de otra ventana.
  useEffect(() => {
    guardarKitEnCurso({ formulario })
  }, [formulario])

  // El kit que se ve (con sus cambios: colores, logo, textos) se guarda cada vez que cambia; al volver se pide de
  // nuevo al servidor para mostrarlo tal como quedó.
  useEffect(() => {
    guardarKitEnCurso({ kit: mostrarResultado ? kit : null })
  }, [kit, mostrarResultado])

  useEffect(() => {
    if (!previo?.kit?.id || previo?.promesa) return undefined
    let activo = true
    obtenerKitMarca(previo.kit.id)
      .then((actual) => activo && setKit(actual))
      .catch(() => {})
    return () => {
      activo = false
    }
    // Solo al abrir la pantalla.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  // Si el kit se seguía creando al salir, se espera ese mismo pedido (no se pide otro).
  useEffect(() => {
    if (!previo?.promesa) return undefined
    let activo = true
    previo.promesa
      .then((creado) => {
        if (!activo) return
        setKit(creado)
        setMostrarResultado(true)
        setAviso({ tipo: 'exito', texto: '¡Kit de Marca generado correctamente!' })
        listarKitsMarca().then(setKitsGuardados).catch(() => {})
      })
      .catch((error) => activo && setAviso({ tipo: 'error', texto: error?.message || 'No se pudo generar el Kit de Marca.' }))
      .finally(() => activo && setGenerando(false))
    return () => {
      activo = false
    }
    // Solo al abrir la pantalla.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])
  const [editando, setEditando] = useState(false)
  // HU-29: el editor del logo se abre aparte del editor de la HU-32.
  const [editandoLogo, setEditandoLogo] = useState(false)
  // HU-30: el editor de colores también se abre aparte.
  const [editandoColores, setEditandoColores] = useState(false)
  const [editandoIdentidad, setEditandoIdentidad] = useState(false)

  useEffect(() => {
    listarKitsMarca()
      .then(setKitsGuardados)
      .catch(() => setKitsGuardados([]))
  }, [])

  // Nombre y rubro ya están en "Mi negocio": se rellenan solos (se pueden cambiar) para no pedirlos dos veces.
  useEffect(() => {
    let activo = true
    obtenerPerfil()
      .then((perfil) => {
        if (!activo) return
        setFormulario((actual) => ({
          ...actual,
          nombreNegocio: actual.nombreNegocio || perfil.nombreComercial || '',
          sector: actual.sector || perfil.rubro || '',
        }))
      })
      .catch(() => {})
    return () => {
      activo = false
    }
  }, [])

  function cambiarCampo(campo, valor) {
    setFormulario((actual) => ({ ...actual, [campo]: valor }))
    setErrores((actuales) => ({ ...actuales, [campo]: undefined }))
  }

  async function generar() {
    setAviso(null)
    const erroresLocales = validar(formulario)
    setErrores(erroresLocales)
    if (Object.keys(erroresLocales).length > 0) return

    setGenerando(true)
    try {
      const promesa = generarKitMarca({ ...formulario })
      guardarKitEnCurso({ promesa, kit: null })
      promesa.then(
        (creado) => guardarKitEnCurso({ promesa: null, kit: creado }),
        () => guardarKitEnCurso({ promesa: null }),
      )
      const creado = await promesa
      setKit(creado)
      // V77: el kit nuevo queda activo y el anterior deja de serlo.
      setKitsGuardados((actuales) => [...actuales.map((k) => ({ ...k, activo: false })), creado])
      setMostrarResultado(true)
      setAviso({ tipo: 'exito', texto: '¡Kit de Marca generado correctamente!' })
    } catch (error) {
      if (error.status === 404 && error.codigo === 'PERFIL_NO_ENCONTRADO') {
        setAviso({ tipo: 'error', texto: 'Primero completa tu perfil de negocio.' })
      } else if (error.codigo === 'IA_NO_DISPONIBLE' || error.codigo === 'LIMITE_TOKENS') {
        // LIMITE_TOKENS: ya usó los tokens de IA de su plan este mes (el mensaje lo explica).
        setAviso({ tipo: 'error', texto: error.message })
      } else if (error.status === 400 && error.detalles) {
        const delServidor = {}
        for (const [campo, mensajes] of Object.entries(error.detalles)) {
          delServidor[campo] = Array.isArray(mensajes) ? mensajes[0] : String(mensajes)
        }
        setErrores(delServidor)
        setAviso({ tipo: 'error', texto: 'Revisa los campos marcados.' })
      } else {
        setAviso({ tipo: 'error', texto: 'No se pudo generar el Kit de Marca.' })
      }
    } finally {
      setGenerando(false)
    }
  }

  // Antes llamaba a generar(), que revisa el formulario: al abrir un kit guardado el formulario está vacío, la
  // validación fallaba sin mostrarse y el botón "no hacía nada" (y al aceptar salía el error del estilo visual).
  async function pedirOtraVersion() {
    if (!kit?.id) return generar()
    setAviso(null)
    setGenerando(true)
    try {
      const nuevo = await pedirOtraVersionKit(kit.id)
      setKit(nuevo)
      setKitsGuardados((actuales) => [...actuales.map((k) => ({ ...k, activo: false })), nuevo])
      setAviso({ tipo: 'exito', texto: 'Listo: esta es otra versión de tu Kit de Marca.' })
    } catch (error) {
      setAviso({ tipo: 'error', texto: error?.message || 'No se pudo generar otra versión.' })
    } finally {
      setGenerando(false)
    }
  }

  function aceptarKit() {
    setKit(null)
    setMostrarResultado(false)
    setAviso({ tipo: 'exito', texto: 'Kit de Marca aceptado. Ya puedes usarlo en tu negocio.' })
  }

  function volverAlFormulario() {
    setMostrarResultado(false)
    setAviso(null)
  }

  // V77: "Usar este kit". Desde ahí los anuncios nuevos, la imagen final, el video y el afiche usan esa marca.
  async function usarKit(id) {
    setAviso(null)
    try {
      const activado = await activarKitMarca(id)
      setKitsGuardados((actuales) => actuales.map((k) => ({ ...k, activo: k.id === activado.id })))
      setKit((abierto) => (abierto?.id === activado.id ? { ...abierto, activo: true } : abierto))
      setAviso({ tipo: 'exito', texto: `Listo: tus anuncios usarán el kit de "${activado.nombreNegocio}".` })
    } catch (error) {
      setAviso({ tipo: 'error', texto: error?.message || 'No se pudo cambiar el kit activo.' })
    }
  }

  // HU-32: abre un kit guardado; se pide otra vez a Spring para mostrar lo último que se guardó.
  async function abrirKit(id) {
    setAviso(null)
    try {
      setKit(await obtenerKitMarca(id))
      setEditando(false)
      setMostrarResultado(true)
    } catch {
      setAviso({ tipo: 'error', texto: 'No se pudo abrir el Kit de Marca.' })
    }
  }

  function empezarEdicion() {
    setAviso(null)
    setEditando(true)
  }

  function cancelarEdicion() {
    setEditando(false)
  }

  // HU-32: vuelve al kit con los cambios que devolvió Spring.
  function terminarEdicion(actualizado) {
    setKit(actualizado)
    setKitsGuardados((actuales) => actuales.map((k) => (k.id === actualizado.id ? actualizado : k)))
    setEditando(false)
    setAviso({ tipo: 'exito', texto: 'Cambios guardados' })
  }

  // Identidad de marca: después de elegir eslogan o logo se refresca el kit sin salir del resultado.
  function actualizarKit(actualizado) {
    setKit(actualizado)
    setKitsGuardados((actuales) => actuales.map((k) => (k.id === actualizado.id ? actualizado : k)))
  }

  // HU-29: editor interactivo del logo.
  function empezarEdicionLogo() {
    setAviso(null)
    setEditandoLogo(true)
  }

  function cancelarEdicionLogo() {
    setEditandoLogo(false)
  }

  function terminarEdicionLogo(actualizado) {
    setKit(actualizado)
    setKitsGuardados((actuales) => actuales.map((k) => (k.id === actualizado.id ? actualizado : k)))
    setEditandoLogo(false)
    setAviso({ tipo: 'exito', texto: 'Logo guardado como una versión nueva del kit' })
  }

  // HU-30: editor de colores.
  function empezarEdicionColores() {
    setAviso(null)
    setEditandoColores(true)
  }

  function cancelarEdicionColores() {
    setEditandoColores(false)
  }

  function terminarEdicionColores(actualizado) {
    setKit(actualizado)
    setKitsGuardados((actuales) => actuales.map((k) => (k.id === actualizado.id ? actualizado : k)))
    setEditandoColores(false)
    setAviso({ tipo: 'exito', texto: 'Colores guardados como una versión nueva del kit' })
  }

  // HU-31: editor de identidad visual (tipografías y voz de marca).
  function empezarEdicionIdentidad() {
    setAviso(null)
    setEditandoIdentidad(true)
  }

  function cancelarEdicionIdentidad() {
    setEditandoIdentidad(false)
  }

  function terminarEdicionIdentidad(actualizado) {
    setKit(actualizado)
    setKitsGuardados((actuales) => actuales.map((k) => (k.id === actualizado.id ? actualizado : k)))
    setEditandoIdentidad(false)
    setAviso({ tipo: 'exito', texto: 'Identidad guardada: tus próximos anuncios usarán esta voz' })
  }

  function reiniciar() {
    setFormulario(FORMULARIO_VACIO)
    setErrores({})
    setKit(null)
    setMostrarResultado(false)
    setAviso(null)
  }

  return {
    formulario,
    errores,
    kit,
    mostrarResultado,
    aviso,
    generando,
    estilos: ESTILOS_VISUALES,
    cambiarCampo,
    generar,
    pedirOtraVersion,
    aceptarKit,
    volverAlFormulario,
    reiniciar,
    kitsGuardados,
    usarKit,
    editando,
    abrirKit,
    empezarEdicion,
    cancelarEdicion,
    terminarEdicion,
    actualizarKit,
    editandoLogo,
    empezarEdicionLogo,
    cancelarEdicionLogo,
    terminarEdicionLogo,
    editandoColores,
    empezarEdicionColores,
    cancelarEdicionColores,
    terminarEdicionColores,
    editandoIdentidad,
    empezarEdicionIdentidad,
    cancelarEdicionIdentidad,
    terminarEdicionIdentidad,
  }
}