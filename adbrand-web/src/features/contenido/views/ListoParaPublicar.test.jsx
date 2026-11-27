// Listo para publicar: texto con hashtags, enviar por WhatsApp y afiche con QR solo si hay celular.
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { descargarImagenFinal, descargarVideoAnuncio, prepararPublicacion } from '../models/anunciosApi'
import { conCondiciones, htmlAfiche, sinTitular, telefonoDe, vigenciaDe } from '../viewmodels/useListoParaPublicar'
import ListoParaPublicar from './ListoParaPublicar'

vi.mock('../models/anunciosApi', async (importOriginal) => ({
  ...(await importOriginal()),
  prepararPublicacion: vi.fn(),
  descargarVideoAnuncio: vi.fn(),
  disponibilidadVideoIa: vi.fn(() => Promise.resolve({ disponible: false, motivo: 'PLAN', usados: 0, limite: 3 })),
  descargarImagenFinal: vi.fn(),
}))

const CON_WHATSAPP = {
  id: 5,
  textoParaPublicar: '¡2x1 en panetones!\n\n📲 Pide por WhatsApp: https://wa.me/51987654321\n\n#PanaderiaRosa #ComproLocal',
  hashtags: ['#PanaderiaRosa', '#ComproLocal'],
  enlaceWhatsapp: 'https://wa.me/51987654321',
  tieneWhatsapp: true,
}

describe('ListoParaPublicar', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    descargarImagenFinal.mockResolvedValue(new Blob(['jpg'], { type: 'image/jpeg' }))
    URL.createObjectURL = vi.fn(() => 'blob:imagen')
    URL.revokeObjectURL = vi.fn()
  })

  it('muestra el texto con hashtags y deja enviarlo por WhatsApp', async () => {
    prepararPublicacion.mockResolvedValue(CON_WHATSAPP)
    const clics = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function () {
      clics.enlaces.push(this.href)
    })
    clics.enlaces = []
    render(<ListoParaPublicar anuncioId={5} />)

    await userEvent.click(screen.getByRole('button', { name: '📣 Listo para publicar' }))

    expect(prepararPublicacion).toHaveBeenCalledWith(5)
    expect(await screen.findByText('#PanaderiaRosa')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: '🖨 Afiche con QR para tu local' })).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Compartir por WhatsApp' }))
    await userEvent.click(screen.getByRole('button', { name: '💬 A un chat o grupo' }))
    // En la computadora abre WhatsApp Web directo (wa.me dejaba la web trabada).
    expect(clics.enlaces.some((href) => href.startsWith('https://web.whatsapp.com/send?text='))).toBe(true)
    clics.mockRestore()
  })

  it('HU 10: cambia a la versión de otra red sin volver a llamar a la IA', async () => {
    prepararPublicacion
      .mockResolvedValueOnce({ ...CON_WHATSAPP, red: 'INSTAGRAM', redes: ['INSTAGRAM', 'FACEBOOK', 'WHATSAPP'] })
      .mockResolvedValueOnce({
        ...CON_WHATSAPP,
        textoParaPublicar: 'Texto más largo para Facebook #PanaderiaRosa',
        red: 'FACEBOOK',
        redes: ['INSTAGRAM', 'FACEBOOK', 'WHATSAPP'],
      })
    render(<ListoParaPublicar anuncioId={5} />)
    await userEvent.click(screen.getByRole('button', { name: '📣 Listo para publicar' }))

    expect(await screen.findByRole('group', { name: 'Red social' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Instagram' })).toHaveAttribute('aria-pressed', 'true')
    await userEvent.click(screen.getByRole('button', { name: 'Facebook' }))

    expect(prepararPublicacion).toHaveBeenLastCalledWith(5, 'FACEBOOK')
    expect(await screen.findByText(/Texto más largo para Facebook/)).toBeInTheDocument()
  })

  it('sin celular no ofrece el afiche y explica cómo activarlo', async () => {
    prepararPublicacion.mockResolvedValue({ ...CON_WHATSAPP, enlaceWhatsapp: null, tieneWhatsapp: false })
    const irAMiCuenta = vi.fn()
    render(<ListoParaPublicar anuncioId={5} irAMiCuenta={irAMiCuenta} />)

    await userEvent.click(screen.getByRole('button', { name: '📣 Listo para publicar' }))

    expect(await screen.findByText(/Agrega tu celular en/)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Afiche con QR/ })).toBeNull()
    await userEvent.click(screen.getByRole('button', { name: 'Mi Cuenta' }))
    expect(irAMiCuenta).toHaveBeenCalled()
  })

  it('HU 64: muestra lo que falta según INDECOPI y agrega la fecha y el stock al texto', async () => {
    prepararPublicacion.mockResolvedValue({
      ...CON_WHATSAPP,
      observaciones: [
        { codigo: 'FALTA_VIGENCIA', titulo: 'Di hasta cuándo vale la promoción', detalle: '…' },
        { codigo: 'FALTA_STOCK', titulo: 'Indica cuántas unidades hay', detalle: '…' },
      ],
    })
    render(<ListoParaPublicar anuncioId={5} />)
    await userEvent.click(screen.getByRole('button', { name: '📣 Listo para publicar' }))

    expect(await screen.findByText(/Tu oferta, sin multas/)).toBeInTheDocument()
    await userEvent.type(screen.getByLabelText('Unidades disponibles'), '50')

    expect(screen.getByText(/Hasta agotar stock \(50 unidades\)\./)).toBeInTheDocument()
  })

  it('HU 64: si el anuncio está en el calendario usa esa fecha y no la vuelve a pedir', async () => {
    prepararPublicacion.mockResolvedValue({
      ...CON_WHATSAPP,
      vigenciaSugerida: '2026-12-24',
      observaciones: [{ codigo: 'FALTA_VIGENCIA', titulo: 'Di hasta cuándo vale la promoción', detalle: '…' }],
    })
    render(<ListoParaPublicar anuncioId={5} />)
    await userEvent.click(screen.getByRole('button', { name: '📣 Listo para publicar' }))

    expect(await screen.findByText(/Válido hasta el 24\/12\/2026 \(de tu calendario\)/)).toBeInTheDocument()
    expect(screen.queryByLabelText('Válido hasta')).toBeNull()
    await userEvent.click(screen.getByRole('button', { name: 'Cambiar' }))
    expect(screen.getByLabelText('Válido hasta')).toHaveValue('2026-12-24')
  })

  it('la X cierra Listo para publicar para ir a otra publicación', async () => {
    prepararPublicacion.mockResolvedValue({ ...CON_WHATSAPP, observaciones: [] })
    render(<ListoParaPublicar anuncioId={5} />)
    await userEvent.click(screen.getByRole('button', { name: '📣 Listo para publicar' }))

    await userEvent.click(await screen.findByRole('button', { name: 'Cerrar Listo para publicar' }))

    expect(screen.getByRole('button', { name: '📣 Listo para publicar' })).toBeInTheDocument()
  })

  it('WhatsApp a un chat: en el celular comparte la imagen con el texto en un solo mensaje', async () => {
    prepararPublicacion.mockResolvedValue({ ...CON_WHATSAPP, observaciones: [] })
    descargarImagenFinal.mockResolvedValue(new Blob(['jpg'], { type: 'image/jpeg' }))
    navigator.canShare = vi.fn(() => true)
    navigator.share = vi.fn(() => Promise.resolve())
    render(<ListoParaPublicar anuncioId={5} />)
    await userEvent.click(screen.getByRole('button', { name: '📣 Listo para publicar' }))

    await userEvent.click(await screen.findByRole('button', { name: 'Compartir por WhatsApp' }))
    await userEvent.click(screen.getByRole('button', { name: /A un chat o grupo/ }))

    await vi.waitFor(() => expect(navigator.share).toHaveBeenCalledWith(
      expect.objectContaining({ files: [expect.any(File)], text: expect.any(String) }),
    ))
    delete navigator.canShare
    delete navigator.share
  })

  it('HU 64: sin observaciones dice que cumple las reglas', async () => {
    prepararPublicacion.mockResolvedValue({ ...CON_WHATSAPP, observaciones: [] })
    render(<ListoParaPublicar anuncioId={5} />)
    await userEvent.click(screen.getByRole('button', { name: '📣 Listo para publicar' }))

    expect(await screen.findByText(/cumple las reglas básicas/)).toBeInTheDocument()
  })

  it('HU 64: las condiciones van después del texto y antes del enlace y los hashtags', () => {
    const texto = 'Promo 2x1\n\n📲 Pide por WhatsApp: wa.me/51987654321\n\n#Promo'
    expect(conCondiciones(texto, { hasta: '2026-12-24', stock: '50' })).toBe(
      'Promo 2x1\n\nVálido hasta el 24/12/2026 o hasta agotar stock (50 unidades).\n\n📲 Pide por WhatsApp: wa.me/51987654321\n\n#Promo',
    )
    expect(conCondiciones(texto, { hasta: '', stock: '' })).toBe(texto)
  })

  it('Subir a mi estado: pide el anuncio vertical y, en la computadora, lo descarga y explica qué hacer', async () => {
    prepararPublicacion.mockResolvedValue({ ...CON_WHATSAPP, observaciones: [] })
    render(<ListoParaPublicar anuncioId={5} />)
    await userEvent.click(screen.getByRole('button', { name: '📣 Listo para publicar' }))

    await userEvent.click(await screen.findByRole('button', { name: 'Compartir por WhatsApp' }))
    await userEvent.click(screen.getByRole('button', { name: '⭕ A mi estado' }))

    expect(descargarImagenFinal).toHaveBeenCalledWith(5, 'VERTICAL', { hasta: '', stock: '' })
    expect(await screen.findByText(/Añadir estado/)).toBeInTheDocument()
  })

  it('con el plan gratis el video sale con candado y lleva a Planes', async () => {
    prepararPublicacion.mockResolvedValue({ ...CON_WHATSAPP, observaciones: [], videoDisponible: false })
    const irAPlanes = vi.fn()
    render(<ListoParaPublicar anuncioId={5} irAPlanes={irAPlanes} />)
    await userEvent.click(screen.getByRole('button', { name: '📣 Listo para publicar' }))

    await userEvent.click(await screen.findByRole('button', { name: /Video con plantilla · Disponible en planes de pago/ }))

    expect(irAPlanes).toHaveBeenCalled()
    expect(descargarVideoAnuncio).not.toHaveBeenCalled()
  })

  it('HU 65: descarga el video del anuncio para Reels y Estados', async () => {
    prepararPublicacion.mockResolvedValue({ ...CON_WHATSAPP, observaciones: [] })
    descargarVideoAnuncio.mockResolvedValue(new Blob(['mp4'], { type: 'video/mp4' }))
    render(<ListoParaPublicar anuncioId={5} />)
    await userEvent.click(screen.getByRole('button', { name: '📣 Listo para publicar' }))

    await userEvent.click(await screen.findByRole('button', { name: '🎬 Video con plantilla' }))

    expect(descargarVideoAnuncio).toHaveBeenCalledWith(5)
    expect(URL.createObjectURL).toHaveBeenCalled()
  })

  it('HU 61: muestra la imagen con la marca y la pide en el formato elegido', async () => {
    prepararPublicacion.mockResolvedValue({ ...CON_WHATSAPP, observaciones: [] })
    render(<ListoParaPublicar anuncioId={5} />)
    await userEvent.click(screen.getByRole('button', { name: '📣 Listo para publicar' }))

    expect(await screen.findByAltText(/con tu logo, tus colores y tu eslogan/)).toHaveAttribute('src', 'blob:imagen')
    expect(descargarImagenFinal).toHaveBeenCalledWith(5, 'CUADRADO', { hasta: '', stock: '' })

    await userEvent.click(screen.getByRole('button', { name: /Historia o estado/ }))
    expect(descargarImagenFinal).toHaveBeenCalledWith(5, 'VERTICAL', { hasta: '', stock: '' })
    expect(await screen.findByRole('button', { name: 'Descargar imagen' })).toBeEnabled()
  })

  it('HU 61: el afiche lleva el logo, los colores y el eslogan del kit', () => {
    const html = htmlAfiche({
      marca: { nombre: 'Panadería Rosa', eslogan: 'El sabor de tu barrio', logo: 'data:image/png;base64,AAA', colorPrincipal: '#8B4513', colorAcento: '#F2C14E' },
      imagen: 'data:image/jpeg;base64,BBB',
      texto: 'Promo 2x1',
      qr: 'data:image/png;base64,CCC',
    })
    expect(html).toContain('color: #8B4513')
    expect(html).toContain('solid #F2C14E')
    expect(html).toContain('src="data:image/png;base64,AAA"')
    expect(html).toContain('“El sabor de tu barrio”')
  })

  it('el afiche lleva "Hecho con AdBrand.AI" solo con el plan gratis', () => {
    const datos = { marca: { nombre: 'Rosa' }, texto: '', qr: '' }
    expect(htmlAfiche(datos)).toContain('Hecho con AdBrand.AI')
    expect(htmlAfiche({ ...datos, conMarcaAdbrand: false })).not.toContain('Hecho con AdBrand.AI')
  })

  it('HU 62: el afiche destaca la oferta y la vigencia, el titular y el número del WhatsApp', () => {
    const html = htmlAfiche({
      marca: { nombre: 'Café Aroma', eslogan: 'Tu dosis diaria', colorPrincipal: '#6F4E37', colorAcento: '#D4A373' },
      imagen: 'data:image/jpeg;base64,BBB',
      titular: 'Recarga tu jornada con estilo',
      oferta: '-20% en todos los cafés',
      vigencia: vigenciaDe({ hasta: '2026-12-24', stock: '' }),
      texto: 'Ven por tu café favorito.',
      qr: 'data:image/png;base64,CCC',
      telefono: telefonoDe('https://wa.me/51987654321?text=Hola'),
    })
    // La imagen ya trae el titular y la oferta: no se repiten ni se recorta.
    expect(html).not.toContain('<strong>-20% en todos los cafés</strong>')
    expect(html).not.toContain('<h2>Recarga tu jornada con estilo</h2>')
    expect(html).toContain('object-fit: contain')
    expect(html).toContain('Válido hasta el 24/12/2026')
    // Sin imagen, la oferta y el titular van como texto.
    const sinImagen = htmlAfiche({ marca: { nombre: 'Café Aroma' }, imagen: null, titular: 'Recarga tu jornada con estilo',
      oferta: '-20% en todos los cafés', vigencia: '', texto: '', qr: 'data:,', telefono: '' })
    expect(sinImagen).toContain('<strong>-20% en todos los cafés</strong>')
    expect(sinImagen).toContain('<h2>Recarga tu jornada con estilo</h2>')
    expect(html).toContain('+51 987 654 321')
    expect(html).toContain('size: A4 portrait; margin: 0')
  })

  it('HU 62: el texto del afiche no repite el titular y va corto', () => {
    expect(sinTitular('¡Recarga tu jornada con estilo! Ven por tu café favorito.', 'Recarga tu jornada con estilo')).toBe(
      'Ven por tu café favorito.',
    )
    expect(sinTitular('x '.repeat(200), 'Otro').length).toBeLessThanOrEqual(221)
  })

  it('HU 61: un color raro del kit no se mete en el afiche', () => {
    const html = htmlAfiche({ marca: { nombre: 'X', colorPrincipal: 'red;}</style>', logo: 'javascript:alert(1)' }, texto: '', qr: '' })
    expect(html).toContain('color: #4f46e5')
    expect(html).not.toContain('javascript:')
  })

  it('HU 61: las condiciones van antes de la firma con el eslogan', () => {
    const texto = 'Promo 2x1\n\n— Panadería Rosa: “El sabor de tu barrio”\n\n#Promo'
    expect(conCondiciones(texto, { hasta: '', stock: '20' })).toBe(
      'Promo 2x1\n\nHasta agotar stock (20 unidades).\n\n— Panadería Rosa: “El sabor de tu barrio”\n\n#Promo',
    )
  })
})
