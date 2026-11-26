// Model: llamadas a la API de Kit de Marca (HU-11).
import { apiDescargar, apiRequest, TIEMPO_IA } from '../../../shared/services/apiClient'
import { conCache, olvidarDespues } from '../../../shared/services/cacheConsultas'

export const ESTILOS_VISUALES = [
  { valor: 'MINIMALISTA', nombre: 'Minimalista' },
  { valor: 'MODERNO', nombre: 'Moderno' },
  { valor: 'CLASICO', nombre: 'Clásico' },
  { valor: 'DIVERTIDO', nombre: 'Divertido' },
  { valor: 'ELEGANTE', nombre: 'Elegante' },
  { valor: 'TECNOLÓGICO', nombre: 'Tecnológico' },
  { valor: 'ARTESANAL', nombre: 'Artesanal' },
  { valor: 'CORPORATIVO', nombre: 'Corporativo' },
]

export function generarKitMarca(datos) {
  return apiRequest('/kit-marca/generar', { method: 'POST', body: datos, tiempoMaximo: TIEMPO_IA }).then(olvidarDespues('kits'))
}

// "Pedir otra versión": un kit nuevo con los mismos datos con que se pidió este (no depende del formulario).
export function pedirOtraVersionKit(id) {
  return apiRequest(`/kit-marca/${id}/otra-version`, { method: 'POST', tiempoMaximo: TIEMPO_IA }).then(olvidarDespues('kits'))
}

export function obtenerKitMarca(id) {
  return apiRequest(`/kit-marca/${id}`)
}

// La lista de kits la leen Inicio y la pantalla del kit; se guarda unos minutos y se olvida al crear o editar uno.
export function listarKitsMarca() {
  return conCache('kits', () => apiRequest('/kit-marca'))
}

// Kit activo (V77): el kit que usan los anuncios, la imagen final, el video y el afiche. Uno solo por cuenta.
export function activarKitMarca(id) {
  return apiRequest(`/kit-marca/${id}/activo`, { method: 'PUT' }).then(olvidarDespues('kits'))
}

// HU-32: guarda los cambios hechos a mano. 404 si el kit no es de la empresa; 400 si un color está mal escrito.
export function editarKitMarca(id, datos) {
  return apiRequest(`/kit-marca/${id}`, { method: 'PUT', body: datos }).then(olvidarDespues('kits'))
}

// HU-32: historial de ediciones, la más reciente primero.
export function listarVersionesKitMarca(id) {
  return apiRequest(`/kit-marca/${id}/versiones`)
}

// La paleta se guarda como texto, una línea por color: "#2E7D32 - Verde bosque - Confianza".
export function leerPaleta(texto) {
  if (!texto) return []
  return texto
    .split('\n')
    .map((linea) => linea.trim())
    .filter(Boolean)
    .map((linea) => {
      const [hex, ...resto] = linea.split(' - ')
      return { hex: hex.trim(), nombre: resto.join(' - ').trim() }
    })
}
// HU-29: guarda el logo diseñado en el editor; queda como una versión nueva del kit.
// 400 con "campos" si un color o el texto están mal; 404 si el kit no es de la empresa.
export function guardarLogoKitMarca(id, logo) {
  return apiRequest(`/kit-marca/${id}/logo`, { method: 'PUT', body: logo }).then(olvidarDespues('kits'))
}

export const FORMAS_LOGO = [
  { valor: 'CIRCULO', nombre: 'Círculo' },
  { valor: 'CUADRADO', nombre: 'Cuadrado' },
  { valor: 'REDONDEADO', nombre: 'Redondeado' },
]

// Tipografías que la web ya carga (index.css) más dos genéricas que tiene cualquier navegador.
export const TIPOGRAFIAS_LOGO = ['Bricolage Grotesque', 'Plus Jakarta Sans', 'JetBrains Mono', 'Georgia', 'Arial']

// HU-30: guarda solo la paleta como una versión nueva del kit.
// 400 con "campos" (colores[i].hex) si un color está mal escrito, o con codigo COLOR_REPETIDO si se repite uno.
export function guardarColoresKitMarca(id, colores) {
  return apiRequest(`/kit-marca/${id}/colores`, { method: 'PUT', body: { colores } }).then(olvidarDespues('kits'))
}

// HU-31: guarda tipografías y voz de marca como una versión nueva del kit.
// Los anuncios que se generen después escriben con esa voz. 400 con "campos" si falta algo.
export function guardarIdentidadKitMarca(id, identidad) {
  return apiRequest(`/kit-marca/${id}/identidad`, { method: 'PUT', body: identidad }).then(olvidarDespues('kits'))
}

// HU-31: tipografías sugeridas en el editor de identidad (se puede escribir otra).
export const TIPOGRAFIAS_SUGERIDAS = [...TIPOGRAFIAS_LOGO, 'Verdana', 'Times New Roman', 'Trebuchet MS']

// HU-30: texto negro o blanco según qué se lea mejor sobre un color #RRGGBB (luminancia relativa, como en WCAG).
export function textoLegible(hex) {
  const [r, g, b] = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255)
  const canal = (c) => (c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4)
  const luminancia = 0.2126 * canal(r) + 0.7152 * canal(g) + 0.0722 * canal(b)
  return luminancia > 0.4 ? '#1A1A1A' : '#FFFFFF'
}

// Identidad de marca (V70): 3 logos propuestos por la IA (no se guardan hasta elegir uno).
export function proponerLogos(id) {
  return apiRequest(`/kit-marca/${id}/logo/opciones`, { method: 'POST', tiempoMaximo: TIEMPO_IA })
}

// Guarda el logo como imagen (data URL). origen: SUBIDO (ya lo tenía) o IA (lo eligió de las propuestas).
export function guardarLogoImagen(id, imagen, origen) {
  return apiRequest(`/kit-marca/${id}/logo-imagen`, { method: 'PUT', body: { imagen, origen } }).then(olvidarDespues('kits'))
}

export function elegirEslogan(id, eslogan) {
  return apiRequest(`/kit-marca/${id}/eslogan`, { method: 'PUT', body: { eslogan } }).then(olvidarDespues('kits'))
}

// Manual de marca en PDF (logo, eslogan, colores, letras y voz), para la imprenta.
export function descargarManualMarca(id) {
  return apiDescargar(`/kit-marca/${id}/manual`)
}

// Editar el logo con una instrucción corta ("pon la taza más grande"). Devuelve { imagen, retoquesRestantes }
// sin guardarla: se guarda con guardarLogoImagen si la empresa dice "Usar esta versión".
export function retocarLogo(id, instruccion) {
  return apiRequest(`/kit-marca/${id}/logo/retocar`, { method: 'POST', body: { instruccion }, tiempoMaximo: TIEMPO_IA })
}
