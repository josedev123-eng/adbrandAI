// Anuncios automáticos: apagados por defecto; al encenderlos se activan todos los festivos y se puede desmarcar uno.
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { guardarAnunciosAutomaticos, guardarProducto, obtenerAnunciosAutomaticos } from '../models/anunciosAutomaticosApi'
import AnunciosAutomaticos from './AnunciosAutomaticos'

vi.mock('../models/anunciosAutomaticosApi', () => ({
  obtenerAnunciosAutomaticos: vi.fn(),
  guardarAnunciosAutomaticos: vi.fn(),
  guardarProducto: vi.fn(),
  quitarProducto: vi.fn(),
  simularFecha: vi.fn(),
}))

const FESTIVOS = [
  { codigo: 'NAVIDAD', nombre: 'Navidad', fecha: '2026-12-25', activo: true },
  { codigo: 'FIN_DE_ANO', nombre: 'Fin de Año', fecha: '2026-12-31', activo: true },
]

describe('AnunciosAutomaticos', () => {
  beforeEach(() => vi.clearAllMocks())

  it('viene apagado, avisa del gasto de tokens y al encenderlo muestra todos los festivos marcados', async () => {
    obtenerAnunciosAutomaticos.mockResolvedValue({ activo: false, festivos: FESTIVOS, listos: [] })
    guardarAnunciosAutomaticos.mockResolvedValue({ activo: true, festivos: FESTIVOS, listos: [] })
    render(<AnunciosAutomaticos />)

    const interruptor = await screen.findByRole('switch', { name: 'Prepárame los anuncios de cada fecha especial' })
    expect(interruptor).not.toBeChecked()
    expect(screen.getByText(/Esto gastará tokens de tu plan/)).toBeInTheDocument()
    expect(screen.queryByRole('list', { name: 'Próximas fechas' })).toBeNull()

    await userEvent.click(interruptor)

    expect(guardarAnunciosAutomaticos).toHaveBeenCalledWith(true, [])
    const festivos = await screen.findByRole('list', { name: 'Próximas fechas' })
    expect(within(festivos).getAllByRole('checkbox').every((casilla) => casilla.checked)).toBe(true)
  })

  it('al desmarcar un festivo lo guarda como excluido', async () => {
    obtenerAnunciosAutomaticos.mockResolvedValue({ activo: true, festivos: FESTIVOS, listos: [] })
    guardarAnunciosAutomaticos.mockResolvedValue({
      activo: true,
      festivos: [{ ...FESTIVOS[0], activo: false }, FESTIVOS[1]],
      listos: [],
    })
    render(<AnunciosAutomaticos />)

    await userEvent.click(await screen.findByRole('checkbox', { name: /Navidad/ }))

    expect(guardarAnunciosAutomaticos).toHaveBeenCalledWith(true, ['NAVIDAD'])
    expect(await screen.findByRole('checkbox', { name: /Navidad/ })).not.toBeChecked()
  })

  it('deja elegir el producto de una fecha con su foto', async () => {
    obtenerAnunciosAutomaticos.mockResolvedValue({ activo: true, festivos: FESTIVOS, eventos: [], listos: [] })
    guardarProducto.mockResolvedValue({
      activo: true,
      festivos: [{ ...FESTIVOS[0], producto: { descripcion: 'Set de perfumes a S/ 89', conFoto: true } }, FESTIVOS[1]],
      eventos: [],
      listos: [],
    })
    render(<AnunciosAutomaticos />)

    await userEvent.click((await screen.findAllByRole('button', { name: '+ ¿Qué vas a vender este día?' }))[0])
    const formulario = screen.getByRole('form', { name: 'Producto para Navidad' })
    await userEvent.type(within(formulario).getByLabelText('¿Qué vas a vender este día?'), 'Set de perfumes a S/ 89')
    await userEvent.upload(
      within(formulario).getByLabelText('Foto del producto (opcional)'),
      new File(['png'], 'perfume.png', { type: 'image/png' }),
    )
    await userEvent.click(within(formulario).getByRole('button', { name: 'Guardar' }))

    // La foto se lee con FileReader (asíncrono): se espera a que se guarde.
    await vi.waitFor(() => expect(guardarProducto).toHaveBeenCalledWith('NAVIDAD', 'Set de perfumes a S/ 89', expect.stringMatching(/^data:image\/png;base64,/)))
    expect(await screen.findByText(/Set de perfumes a S\/ 89/)).toBeInTheDocument()
  })
})
