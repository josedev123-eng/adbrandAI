// Agrega comprobaciones como toBeInTheDocument() y limpia la pantalla después de cada prueba.
import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach } from 'vitest'
import { olvidarRecordados } from './shared/hooks/useRecordado'

// Los filtros recordados no pasan de una prueba a otra.
afterEach(() => {
  cleanup()
  olvidarRecordados()
})