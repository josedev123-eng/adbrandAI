// Model: anuncios de la empresa para elegir cuál programar (HU 34).
// Usa la lista de "Mis anuncios": así se sabe cuáles canceló el dueño y no se ofrecen para programar hasta que los
// vuelva a activar.
import { apiRequest } from '../../../shared/services/apiClient'

// Devuelve [{ id, fecha, redSocial, oferta, titular, estado }], del más reciente al más antiguo, sin los cancelados.
export async function listarAnuncios() {
  const lista = await apiRequest('/contenido/mis-anuncios')
  return (lista ?? [])
    .filter((anuncio) => !anuncio.cancelado)
    .map((anuncio) => ({
      id: anuncio.id,
      fecha: String(anuncio.fechaCreacion ?? '').slice(0, 10),
      redSocial: anuncio.redSocial,
      oferta: anuncio.titular || anuncio.oferta,
      estado: anuncio.estado,
    }))
}
