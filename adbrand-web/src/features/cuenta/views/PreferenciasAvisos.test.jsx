// "Avisos" en Mi cuenta: las mismas casillas que la app; al tocar una se guarda y, si falla, vuelve como estaba.
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { cambiarPreferenciaAviso, obtenerPreferenciasAvisos } from '../models/preferenciasAvisosApi'
import PreferenciasAvisos from './PreferenciasAvisos'

vi.mock('../models/preferenciasAvisosApi', () => ({
  obtenerPreferenciasAvisos: vi.fn(),
  cambiarPreferenciaAviso: vi.fn(),
}))

const TODAS = { campanas: true, suscripciones: true, novedades: true, todasActivas: true }

describe('PreferenciasAvisos', () => {
  beforeEach(() => vi.clearAllMocks())

  it('muestra las casillas como están y guarda el cambio', async () => {
    obtenerPreferenciasAvisos.mockResolvedValue(TODAS)
    cambiarPreferenciaAviso.mockResolvedValue({ ...TODAS, suscripciones: false, todasActivas: false })
    render(<PreferenciasAvisos />)

    const plan = await screen.findByRole('switch', { name: 'Vencimiento de tu plan' })
    expect(plan).toBeChecked()
    await userEvent.click(plan)

    expect(cambiarPreferenciaAviso).toHaveBeenCalledWith('suscripciones', false)
    expect(screen.getByRole('switch', { name: 'Vencimiento de tu plan' })).not.toBeChecked()
    expect(screen.getByText(/pagos, tokens de IA y de tu cuenta siempre llegan/)).toBeInTheDocument()
  })

  it('si no se pudo guardar, la casilla vuelve como estaba y lo dice', async () => {
    obtenerPreferenciasAvisos.mockResolvedValue(TODAS)
    cambiarPreferenciaAviso.mockRejectedValue(new Error('No se pudo guardar el cambio.'))
    render(<PreferenciasAvisos />)

    await userEvent.click(await screen.findByRole('switch', { name: 'Calendario y anuncios automáticos' }))

    expect(await screen.findByText('No se pudo guardar el cambio.')).toBeInTheDocument()
    expect(screen.getByRole('switch', { name: 'Calendario y anuncios automáticos' })).toBeChecked()
  })
})
