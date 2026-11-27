// La campanita: muestra cuántos avisos hay sin leer; al tocar uno se marca como leído y lleva a su pantalla.
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { marcarAvisoLeido, marcarTodosLeidos, obtenerAvisos } from '../models/avisosApi'
import CampanaAvisos from './CampanaAvisos'

vi.mock('../models/avisosApi', () => ({
  obtenerAvisos: vi.fn(),
  marcarAvisoLeido: vi.fn(() => Promise.resolve()),
  marcarTodosLeidos: vi.fn(() => Promise.resolve()),
}))

const AVISOS = {
  sinLeer: 2,
  avisos: [
    { id: 1, tipo: 'ANUNCIO_SUGERIDO', titulo: 'Tu anuncio para Navidad está listo', cuerpo: 'Revísalo.', pantalla: 'misAnuncios', leido: false, fecha: '2026-12-20T10:00:00' },
    { id: 2, tipo: 'TOKENS', titulo: 'Ya usaste el 80 % de tus tokens', cuerpo: 'Te queda poco.', pantalla: 'planes', leido: false, fecha: '2026-12-19T10:00:00' },
  ],
}

describe('CampanaAvisos', () => {
  beforeEach(() => vi.clearAllMocks())

  it('muestra los avisos sin leer y al tocar uno lo marca y lleva a su pantalla', async () => {
    obtenerAvisos.mockResolvedValue(AVISOS)
    const irA = vi.fn()
    render(<CampanaAvisos pantalla="inicio" irA={irA} />)

    await userEvent.click(await screen.findByRole('button', { name: 'Avisos: 2 sin leer' }))
    await userEvent.click(screen.getByRole('button', { name: /Tu anuncio para Navidad está listo/ }))

    expect(marcarAvisoLeido).toHaveBeenCalledWith(1)
    expect(irA).toHaveBeenCalledWith('misAnuncios')
    expect(screen.getByRole('button', { name: 'Avisos: 1 sin leer' })).toBeInTheDocument()
  })

  it('marca todos como leídos', async () => {
    obtenerAvisos.mockResolvedValue(AVISOS)
    render(<CampanaAvisos pantalla="inicio" irA={vi.fn()} />)

    await userEvent.click(await screen.findByRole('button', { name: 'Avisos: 2 sin leer' }))
    await userEvent.click(screen.getByRole('button', { name: 'Marcar todos como leídos' }))

    expect(marcarTodosLeidos).toHaveBeenCalled()
    expect(screen.getByRole('button', { name: 'Avisos' })).toBeInTheDocument()
  })

  it('sin avisos lo dice', async () => {
    obtenerAvisos.mockResolvedValue({ sinLeer: 0, avisos: [] })
    render(<CampanaAvisos pantalla="inicio" irA={vi.fn()} />)

    await userEvent.click(await screen.findByRole('button', { name: 'Avisos' }))
    expect(screen.getByText('No tienes avisos todavía.')).toBeInTheDocument()
  })
})
