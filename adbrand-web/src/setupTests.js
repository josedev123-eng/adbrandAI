// Agrega comprobaciones como toBeInTheDocument() y limpia la pantalla después de cada prueba.
import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach } from 'vitest'
import { olvidarKitEnCurso } from './features/brandkit/models/kitEnCurso'
import { olvidarPantallaCrearAnuncio } from './features/contenido/models/pantallaCrearAnuncio'
import { olvidarMemoria } from './shared/services/memoriaPantallas'

// Lo que las pantallas guardan al salir (para encontrarlo igual al volver) no pasa de una prueba a otra.
afterEach(() => {
  cleanup()
  olvidarKitEnCurso()
  olvidarPantallaCrearAnuncio()
  olvidarMemoria()
})
