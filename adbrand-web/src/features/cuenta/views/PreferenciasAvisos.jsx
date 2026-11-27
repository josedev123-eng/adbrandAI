// View: "Avisos" en Mi cuenta. Qué avisos quiere recibir la empresa en el celular y por correo.
import { OPCIONES_AVISOS, usePreferenciasAvisos } from '../viewmodels/usePreferenciasAvisos'

export default function PreferenciasAvisos() {
  const { preferencias, error, alternar } = usePreferenciasAvisos()

  return (
    <section className="tarjeta cuenta-avisos" aria-labelledby="cuenta-avisos-titulo">
      <h2 id="cuenta-avisos-titulo" className="formulario-titulo">
        Avisos
      </h2>
      <p className="cuenta-avisos-ayuda">
        Elige qué avisos quieres recibir en tu celular y por correo. Es lo mismo que en la app: si lo cambias aquí, se
        cambia allá.
      </p>
      {preferencias && (
        <ul className="cuenta-avisos-lista">
          {OPCIONES_AVISOS.map((opcion) => (
            <li key={opcion.campo}>
              <label className="interruptor">
                <input
                  type="checkbox"
                  role="switch"
                  checked={Boolean(preferencias[opcion.campo])}
                  onChange={() => alternar(opcion.campo)}
                  aria-label={opcion.titulo}
                />
                <span>
                  <strong>{opcion.titulo}</strong>
                  <small>{opcion.detalle}</small>
                </span>
              </label>
            </li>
          ))}
        </ul>
      )}
      <p className="cuenta-avisos-nota">
        Los avisos de pagos, tokens de IA y de tu cuenta siempre llegan, porque son importantes. En la web, todos se
        guardan en la campanita 🔔.
      </p>
      {error && <p className="campo-error">{error}</p>}
    </section>
  )
}
