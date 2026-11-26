// View HU 66: "Editar texto del video". Titular, texto de apoyo, poner o quitar el logo y el eslogan, y el texto
// arriba o abajo. No gasta: se rehace sobre la misma animación de la IA (la duración no cambia).
import { useState } from 'react'

export const MAX_TITULAR = 150
export const MAX_TEXTO = 200

export default function EditarVideoIa({ video, aplicando, alAplicar, alCancelar }) {
  const [titular, setTitular] = useState(video?.titular ?? '')
  const [texto, setTexto] = useState(video?.texto ?? '')
  const [conLogo, setConLogo] = useState(video?.conLogo ?? true)
  const [conEslogan, setConEslogan] = useState(video?.conEslogan ?? true)
  const [posicion, setPosicion] = useState(video?.posicion ?? 'ABAJO')

  function enviar(evento) {
    evento.preventDefault()
    alAplicar({ titular, texto, conLogo, conEslogan, posicion })
  }

  return (
    <form className="video-ia-edicion" onSubmit={enviar} aria-label="Editar texto del video">
      <label className="campo">
        <span>Titular</span>
        <input
          type="text"
          value={titular}
          maxLength={MAX_TITULAR}
          onChange={(e) => setTitular(e.target.value)}
          placeholder="Ej.: 2x1 solo hoy"
          disabled={aplicando}
        />
        <small>{titular.length}/{MAX_TITULAR}</small>
      </label>
      <label className="campo">
        <span>Texto (debajo del titular, opcional)</span>
        <textarea
          value={texto}
          maxLength={MAX_TEXTO}
          rows={2}
          onChange={(e) => setTexto(e.target.value)}
          placeholder="Ej.: Válido hasta el domingo en todas nuestras tiendas"
          disabled={aplicando}
        />
        <small>{texto.length}/{MAX_TEXTO}</small>
      </label>
      <fieldset className="campo" disabled={aplicando}>
        <legend>Dónde va el texto</legend>
        <label className="campo-casilla">
          <input type="radio" name="posicion" value="ARRIBA" checked={posicion === 'ARRIBA'} onChange={() => setPosicion('ARRIBA')} />
          <span>Arriba</span>
        </label>
        <label className="campo-casilla">
          <input type="radio" name="posicion" value="ABAJO" checked={posicion === 'ABAJO'} onChange={() => setPosicion('ABAJO')} />
          <span>Abajo</span>
        </label>
      </fieldset>
      <label className="campo-casilla">
        <input type="checkbox" checked={conLogo} onChange={(e) => setConLogo(e.target.checked)} disabled={aplicando} />
        <span>Poner mi logo</span>
      </label>
      <label className="campo-casilla">
        <input type="checkbox" checked={conEslogan} onChange={(e) => setConEslogan(e.target.checked)} disabled={aplicando} />
        <span>Poner mi eslogan (al final del video)</span>
      </label>
      <p className="publicar-ayuda">Editar es gratis: no usa tus videos del mes. Rehacer el video tarda 1 a 2 minutos.</p>
      <div className="acciones">
        <button type="submit" className="boton-primario" disabled={aplicando} aria-busy={aplicando}>
          {aplicando ? 'Aplicando cambios…' : 'Aplicar cambios'}
        </button>
        <button type="button" className="boton-secundario" onClick={alCancelar} disabled={aplicando}>
          Cancelar
        </button>
      </div>
    </form>
  )
}
