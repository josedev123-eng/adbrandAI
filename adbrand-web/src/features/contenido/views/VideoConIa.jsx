// View HU 66: botón "Video con IA" del plan Premium. Con otro plan sale con candado y lleva a Planes.
import { useVideoConIa } from '../viewmodels/useVideoConIa'
import IconoCandado, { IncluidoEnPlan } from '../../../shared/components/IconoCandado'
import EditarVideoIa from './EditarVideoIa'

export default function VideoConIa({ anuncioId, irAPlanes }) {
  const {
    disponibilidad,
    video,
    urlVideo,
    creando,
    error,
    crear,
    descargar,
    editando,
    aplicando,
    abrirEdicion,
    cerrarEdicion,
    aplicarEdicion,
  } = useVideoConIa(anuncioId)
  if (!disponibilidad) return null

  const quedan = Math.max(0, disponibilidad.limite - disponibilidad.usados)

  if (disponibilidad.motivo === 'PLAN') {
    return (
      <div className="video-ia">
        <button
          type="button"
          className="boton-secundario boton-bloqueado"
          onClick={irAPlanes}
          disabled={!irAPlanes}
          title="La IA anima la foto de tu anuncio: es del plan Premium"
        >
          <IconoCandado /> Video con IA · <span>Disponible en Premium · Mejorar plan</span>
        </button>
      </div>
    )
  }

  return (
    <div className="video-ia">
      <IncluidoEnPlan plan="Premium" />
      <button aria-busy={creando} type="button" className="boton-ia" onClick={crear} disabled={creando || quedan === 0}>
        {creando ? '✨ La IA está creando tu video' : '✨ Video con IA'}
      </button>
      <p className="publicar-ayuda">
        {quedan === 0
          ? `Ya usaste tus ${disponibilidad.limite} videos con IA de este mes. Se renuevan el día 1.`
          : `La IA anima la foto de tu anuncio y le pone tu marca. Te quedan ${quedan} de ${disponibilidad.limite} este mes.`}
      </p>
      {creando && (
        <div className="video-ia-avance" role="status">
          <div className="video-ia-barra" style={{ width: `${Math.max(8, video?.progreso ?? 8)}%` }} />
          <span>Tarda de 1 a 3 minutos. Puedes seguir aquí; se descargará solo al terminar.</span>
        </div>
      )}
      {urlVideo && (
        <div className="video-ia-listo">
          <video src={urlVideo} controls playsInline aria-label="Tu video con IA" style={{ width: '100%', maxWidth: 320, borderRadius: 12 }} />
          <button type="button" className="boton-secundario" onClick={descargar} disabled={aplicando}>
            Descargar video
          </button>
          {video?.editable && !editando && (
            <button type="button" className="boton-secundario" onClick={abrirEdicion}>
              ✏️ Editar texto del video
            </button>
          )}
          {editando && (
            <EditarVideoIa video={video} aplicando={aplicando} alAplicar={aplicarEdicion} alCancelar={cerrarEdicion} />
          )}
          <p className="publicar-ayuda">Este es el video de este anuncio. Si pides otro, se usa otro de tus {disponibilidad.limite} del mes.</p>
        </div>
      )}
      {error && <p className="campo-error">{error}</p>}
    </div>
  )
}
