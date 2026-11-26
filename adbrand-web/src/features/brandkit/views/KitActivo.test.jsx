// Kit activo (V77): los anuncios usan un solo kit; en "Tus kits guardados" se ve cuál es y se puede cambiar.
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { activarKitMarca, listarKitsMarca } from '../models/brandkitApi'
import SolicitarKitMarcaView from './SolicitarKitMarcaView'

vi.mock('../models/brandkitApi', async (importOriginal) => ({
  ...(await importOriginal()),
  listarKitsMarca: vi.fn(),
  activarKitMarca: vi.fn(),
}))
vi.mock('../../negocio/models/perfilNegocioApi', () => ({ obtenerPerfil: vi.fn(() => Promise.resolve({})) }))

const KITS = [
  { id: 1, nombreNegocio: 'Panadería clásica', sector: 'Panadería', paletaColores: '', activo: false },
  { id: 2, nombreNegocio: 'Panadería moderna', sector: 'Panadería', paletaColores: '', activo: true },
]

describe('Kit activo', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    listarKitsMarca.mockResolvedValue(KITS)
  })

  it('marca el kit activo y deja usar otro', async () => {
    activarKitMarca.mockResolvedValue({ ...KITS[0], activo: true })
    render(<SolicitarKitMarcaView />)

    const lista = await screen.findByRole('region', { name: 'Tus kits guardados' })
    const filas = within(lista).getAllByRole('listitem')
    expect(within(filas[1]).getByText('✓ Kit activo')).toBeInTheDocument()
    expect(within(filas[0]).queryByText('✓ Kit activo')).toBeNull()

    await userEvent.click(within(filas[0]).getByRole('button', { name: 'Usar este kit' }))

    expect(activarKitMarca).toHaveBeenCalledWith(1)
    expect(await within(filas[0]).findByText('✓ Kit activo')).toBeInTheDocument()
    expect(within(filas[1]).getByRole('button', { name: 'Usar este kit' })).toBeInTheDocument()
    expect(screen.getByText(/tus anuncios usarán el kit de "Panadería clásica"/)).toBeInTheDocument()
  })
})
