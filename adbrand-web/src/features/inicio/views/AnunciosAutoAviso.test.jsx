// Para descubrir los anuncios automáticos: aviso antes de una fecha grande y tarjeta "Nuevo" en Inicio.
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { cerrarAviso, guardarAnunciosAutomaticos, obtenerSugerencia } from '../../calendario/models/anunciosAutomaticosApi'
import AnunciosAutoAviso from './AnunciosAutoAviso'

vi.mock('../../calendario/models/anunciosAutomaticosApi', () => ({
  obtenerSugerencia: vi.fn(),
  cerrarAviso: vi.fn(() => Promise.resolve()),
  guardarAnunciosAutomaticos: vi.fn(() => Promise.resolve({})),
}))

describe('AnunciosAutoAviso', () => {
  beforeEach(() => vi.clearAllMocks())

  it('antes de un festivo dice cuántos días faltan; "Sí" enciende la función y lleva a elegir el producto', async () => {
    const en10 = new Date()
    en10.setDate(en10.getDate() + 10)
    const fecha = `${en10.getFullYear()}-${String(en10.getMonth() + 1).padStart(2, '0')}-${String(en10.getDate()).padStart(2, '0')}`
    obtenerSugerencia.mockResolvedValue({ nuevo: true, proximaFecha: { codigo: 'NAVIDAD', nombre: 'Navidad', fecha } })
    const alAbrirCalendario = vi.fn()
    render(<AnunciosAutoAviso alAbrirCalendario={alAbrirCalendario} />)

    expect(await screen.findByRole('heading', { name: /Faltan 10 días para Navidad\. ¿Quieres que preparemos tu anuncio\?/ })).toBeInTheDocument()
    expect(screen.getByText(/Esto gastará tokens de tu plan/)).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Sí, prepáralo' }))

    expect(guardarAnunciosAutomaticos).toHaveBeenCalledWith(true, [])
    expect(alAbrirCalendario).toHaveBeenCalled()
    expect(sessionStorage.getItem('adbrand.productoPendiente')).toBe('NAVIDAD')
  })

  it('"Ahora no" no lo vuelve a mostrar para esa fecha', async () => {
    obtenerSugerencia.mockResolvedValue({ nuevo: false, proximaFecha: { codigo: 'NAVIDAD', nombre: 'Navidad', fecha: '2026-12-25' } })
    render(<AnunciosAutoAviso />)

    await userEvent.click(await screen.findByRole('button', { name: 'Ahora no' }))

    expect(cerrarAviso).toHaveBeenCalledWith('NAVIDAD-2026')
    expect(screen.queryByRole('heading', { name: /Navidad/ })).toBeNull()
    expect(guardarAnunciosAutomaticos).not.toHaveBeenCalled()
  })

  it('sin fecha cerca muestra la tarjeta Nuevo y se puede cerrar', async () => {
    obtenerSugerencia.mockResolvedValue({ nuevo: true, proximaFecha: null })
    render(<AnunciosAutoAviso />)

    expect(await screen.findByRole('heading', { name: 'Anuncios listos para tus fechas' })).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Cerrar' }))
    expect(cerrarAviso).toHaveBeenCalledWith('NUEVO')
  })
})
