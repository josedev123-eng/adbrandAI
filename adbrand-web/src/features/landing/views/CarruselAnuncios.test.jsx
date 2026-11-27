// Carrusel de ejemplos de la landing: avanza cada 5 s, se pausa, responde al teclado y respeta "reducir movimiento".
import { act, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import CarruselAnuncios from './CarruselAnuncios'
import { EJEMPLOS } from '../models/ejemplosAnuncios'
import { INTERVALO_CARRUSEL } from '../viewmodels/useCarrusel'

function ejemploVisible() {
  const activo = screen.getByRole('button', { current: true })
  return activo.getAttribute('aria-label')
}

function pedirMenosMovimiento(si) {
  window.matchMedia = vi.fn().mockImplementation((consulta) => ({ matches: si && consulta.includes('reduce'), media: consulta }))
}

describe('CarruselAnuncios', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    pedirMenosMovimiento(false)
  })

  afterEach(() => {
    vi.useRealTimers()
    delete window.matchMedia
  })

  it('avanza solo cada 5 segundos y vuelve al primero al final', () => {
    render(<CarruselAnuncios />)
    expect(ejemploVisible()).toContain(EJEMPLOS[0].negocio)

    act(() => vi.advanceTimersByTime(INTERVALO_CARRUSEL))
    expect(ejemploVisible()).toContain(EJEMPLOS[1].negocio)

    act(() => vi.advanceTimersByTime(INTERVALO_CARRUSEL * 2))
    expect(ejemploVisible()).toContain(EJEMPLOS[0].negocio)
  })

  it('se pausa con el mouse encima y sigue al salir', () => {
    render(<CarruselAnuncios />)
    const carrusel = screen.getByRole('region', { name: /Ejemplos de anuncios/ })

    fireEvent.mouseEnter(carrusel)
    act(() => vi.advanceTimersByTime(INTERVALO_CARRUSEL * 2))
    expect(ejemploVisible()).toContain(EJEMPLOS[0].negocio)

    fireEvent.mouseLeave(carrusel)
    act(() => vi.advanceTimersByTime(INTERVALO_CARRUSEL))
    expect(ejemploVisible()).toContain(EJEMPLOS[1].negocio)
  })

  it('cambia con las flechas del teclado, los botones y los puntos', () => {
    render(<CarruselAnuncios />)
    const carrusel = screen.getByRole('region', { name: /Ejemplos de anuncios/ })

    fireEvent.keyDown(carrusel, { key: 'ArrowRight' })
    expect(ejemploVisible()).toContain(EJEMPLOS[1].negocio)
    fireEvent.keyDown(carrusel, { key: 'ArrowLeft' })
    fireEvent.keyDown(carrusel, { key: 'ArrowLeft' })
    expect(ejemploVisible()).toContain(EJEMPLOS[2].negocio)

    fireEvent.click(screen.getByRole('button', { name: 'Ejemplo siguiente' }))
    expect(ejemploVisible()).toContain(EJEMPLOS[0].negocio)
    fireEvent.click(screen.getByRole('button', { name: `Ver ejemplo 2: ${EJEMPLOS[1].negocio}` }))
    expect(ejemploVisible()).toContain(EJEMPLOS[1].negocio)
  })

  it('con "reducir movimiento" no avanza solo', () => {
    pedirMenosMovimiento(true)
    render(<CarruselAnuncios />)

    act(() => vi.advanceTimersByTime(INTERVALO_CARRUSEL * 3))
    expect(ejemploVisible()).toContain(EJEMPLOS[0].negocio)
  })
})
