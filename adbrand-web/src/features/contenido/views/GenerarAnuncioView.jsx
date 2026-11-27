// View: "Generar → Elegir". Formulario de la oferta, 4 opciones (texto + imagen) para elegir
// y la tarjeta del anuncio elegido. La lógica está en useGenerarAnuncio.
import { NOMBRES_TONO } from '../models/anunciosApi'
import { MAXIMO_OFERTA, useGenerarAnuncio } from '../viewmodels/useGenerarAnuncio'
import { useSegundosEsperando } from '../viewmodels/useSegundosEsperando'
import { generacionActual } from '../models/generacionEnCurso'
import './GenerarAnuncioView.css'

function TarjetaOpcion({ opcion, eligiendoId, alElegir }) {
  const eligiendo = eligiendoId === opcion.id
  return (
    <article className={opcion.elegida ? 'opcion opcion-elegida' : 'opcion'} aria-label={`Opción ${opcion.numero}`}>
      <div className="opcion-imagen">
        {/* Ajuste 14: la opción se ve como el anuncio diseñado (con titular, precio, botón y tu marca). */}
        <img
          src={opcion.diseno ?? opcion.imagen}
          loading="lazy"
          decoding="async"
          alt={`Anuncio de la opción ${opcion.numero} (${opcion.estilo})`}
        />
        <span className="opcion-estilo">{opcion.estilo}</span>
        {opcion.elegida && <span className="opcion-marca">✓ Elegida</span>}
      </div>
      {/* HU 67: cada opción va por un ángulo distinto (precio, antojo, confianza, urgencia) y tiene su titular. */}
      {opcion.angulo && <span className="opcion-angulo">Enfoque: {opcion.angulo}</span>}
      {opcion.titular && <p className="opcion-titular">{opcion.titular}</p>}
      <p className="opcion-texto">{opcion.texto}</p>
      <div className="opcion-pie">
        {(opcion.imagenSimulada || opcion.textoSimulado) && <span className="etiqueta-simulado">De prueba</span>}
        <button aria-busy={eligiendo}
          type="button"
          className={opcion.elegida ? 'boton-secundario' : 'boton-primario'}
          onClick={() => alElegir(opcion.id)}
          disabled={eligiendoId !== null}
        >
          {eligiendo ? 'Guardando' : opcion.elegida ? 'Elegida' : 'Elegir esta'}
        </button>
      </div>
    </article>
  )
}

export default function GenerarAnuncioView({ irAPerfil, irAPlanes, irAMisAnuncios }) {
  const {
    solicitud,
    avisoFoto,
    quitarOcasion,
    errores,
    opciones,
    anuncio,
    opcionElegida,
    aviso,
    faltaPerfil,
    sinCupo,
    generando,
    eligiendoId,
    regenerando,
    copiado,
    instruccion,
    errorInstruccion,
    historial,
    retocando,
    cambiarCampo,
    fotos,
    ponerFoto,
    quitarFoto,
    cambiarInstruccion,
    retocar,
    volverAVersion,
    generar,
    elegir,
    regenerar,
    copiar,
    terminar,
  } = useGenerarAnuncio()

  // Lleva a Mis anuncios y deja "Crear anuncio" limpio para el siguiente.
  function terminarEIrAMisAnuncios() {
    terminar()
    irAMisAnuncios()
  }

  // HU 13: si el filtro lo marcó como dudoso, no se puede copiar para publicarlo.
  const enRevision = anuncio?.estado === 'DUDOSO'
  const cargando = generando || regenerando
  // Cuenta desde que se pidió, aunque el dueño haya salido y vuelto a la pantalla.
  const segundosEsperando = useSegundosEsperando(generando, generacionActual()?.inicio)

  function alEnviar(evento) {
    evento.preventDefault()
    generar()
  }

  return (
    <main className="pagina pagina-anuncio">
      <header className="pagina-cabecera">
        <span className="anuncio-kicker">TU ESPACIO CREATIVO</span>
        <h1>Crear anuncio con IA</h1>
        <p>Escribe tu oferta, la IA te propone 4 opciones con texto e imagen y tú eliges la que más te gusta.</p>
      </header>

      <section className="anuncio-bienvenida" aria-label="Herramientas de creación">
        <div className="anuncio-bienvenida-icono" aria-hidden="true">✦</div>
        <div>
          <strong>Una idea puede convertirse en tu próxima campaña.</strong>
          <p>Elige una red, cuéntanos tu oferta y compara 4 propuestas con el estilo de tu marca.</p>
        </div>
        <span className="anuncio-bienvenida-etiqueta">{faltaPerfil ? 'Falta tu perfil' : 'Listo para crear'}</span>
      </section>

      {faltaPerfil && (
        <div className="aviso aviso-error aviso-con-accion">
          <span>Primero completa el perfil de tu negocio para que la IA sepa cómo escribir.</span>
          <button type="button" className="boton-secundario" onClick={irAPerfil}>
            Completar mi perfil
          </button>
        </div>
      )}
      {sinCupo && (
        <div className="aviso aviso-error aviso-con-accion" role="alert">
          <span>{sinCupo}</span>
          <button type="button" className="boton-primario" onClick={irAPlanes}>
            Ver planes
          </button>
        </div>
      )}
      {aviso && <div className="aviso aviso-error">{aviso}</div>}

      <div className="anuncio-columnas">
        <form className="tarjeta formulario" onSubmit={alEnviar} noValidate>
          {solicitud.ocasion && (
            <p className="anuncio-ocasion" role="status">
              <span>
                ✦ Para <b>{solicitud.ocasion}</b>: el texto y la imagen se ambientarán en esta fecha.
              </span>
              <button type="button" className="boton-enlace" onClick={quitarOcasion}>
                Quitar
              </button>
            </p>
          )}
          <label className={errores.oferta ? 'campo campo-con-error' : 'campo'}>
            <span>¿Qué quieres anunciar?</span>
            <textarea
              rows="4"
              value={solicitud.oferta}
              maxLength={300}
              placeholder="Ej.: 2 panetones por S/ 35 hasta el 24 de diciembre"
              onChange={(e) => cambiarCampo('oferta', e.target.value)}
            />
            {errores.oferta ? (
              <small className="campo-error">{errores.oferta}</small>
            ) : (
              <small className="campo-ayuda">
                {solicitud.oferta.length} / {MAXIMO_OFERTA}
              </small>
            )}
          </label>

          {/* Foto del producto (opcional): así el anuncio muestra lo que de verdad vende. */}
          <div className={errores.foto ? 'campo campo-foto campo-con-error' : 'campo campo-foto'}>
            <span>Fotos de tu producto (opcional, hasta 3)</span>
            {fotos.length > 0 && (
              <ul className="fotos-producto" aria-label="Fotos de tu producto">
                {fotos.map((foto, indice) => (
                  <li key={indice}>
                    <img src={foto} alt={`Foto de tu producto ${indice + 1}`} />
                    <button type="button" onClick={() => quitarFoto(indice)} aria-label={`Quitar la foto ${indice + 1}`}>
                      ×
                    </button>
                  </li>
                ))}
              </ul>
            )}
            {fotos.length < 3 && (
              <label className="foto-subir">
                📷 {fotos.length === 0 ? 'Subir fotos' : 'Agregar otra foto'}
                <input
                  type="file"
                  multiple
                  accept="image/png,image/jpeg"
                  aria-label="Subir fotos de tu producto"
                  onChange={(e) => {
                    ponerFoto(e.target.files)
                    e.target.value = ''
                  }}
                />
              </label>
            )}
            {errores.foto ? (
              <small className="campo-error">{errores.foto}</small>
            ) : (
              <small className="campo-ayuda">
                Sube hasta 3 fotos (JPG o PNG) de lo que promocionas; todas salen juntas en las 4 opciones, cada una con su estilo. Se usan tal cual, o si en tu pedido dices dónde ponerlo (por ej. "mi torta en una fiesta"), la IA arma esa escena con tu producto en 2 de las opciones (planes de pago).
              </small>
            )}
          </div>


          <button aria-busy={generando} className="boton-ia" type="submit" disabled={cargando || eligiendoId !== null || faltaPerfil}>
            {generando ? 'Creando 4 opciones' : '✦ Generar 4 opciones'}
          </button>
        </form>

        <section className="tarjeta resultado" aria-live="polite">
          <div className="resultado-cabecera">
            <h2>Tu anuncio</h2>
            {anuncio && <span className="etiqueta-ia">✦ Generado con IA</span>}
          </div>

          {!anuncio && (
            <p className="resultado-vacio">
              {opciones.length > 0
                ? 'Elige una de las 4 opciones de abajo y aquí aparecerá tu anuncio listo para usar.'
                : 'Aquí aparecerá el anuncio que elijas, con su imagen y su texto listo para copiar.'}
            </p>
          )}

          {anuncio && (
            <>
              {opcionElegida && (
                <div className={retocando ? 'resultado-imagen-marco resultado-imagen-cargando' : 'resultado-imagen-marco'}>
                  <img
                    className="resultado-imagen"
                    src={opcionElegida.diseno ?? opcionElegida.imagen}
                    alt={`Tu anuncio (${opcionElegida.estilo})`}
                  />
                  {retocando && <span className="resultado-imagen-aviso">La IA está retocando tu imagen...</span>}
                </div>
              )}

              {/* "Retocar con prompts cortos": cada instrucción crea una versión nueva de la imagen */}
              {opcionElegida && (
                <form
                  className="retoque"
                  onSubmit={(evento) => {
                    evento.preventDefault()
                    retocar()
                  }}
                  noValidate
                >
                  <label className={errorInstruccion ? 'campo campo-con-error' : 'campo'}>
                    <span>¿Qué quieres cambiar de la foto?</span>
                    <div className="retoque-fila">
                      <input
                        type="text"
                        value={instruccion}
                        maxLength={300}
                        placeholder="Ej.: pon el fondo más claro o escribe &quot;2x1&quot; arriba"
                        onChange={(e) => cambiarInstruccion(e.target.value)}
                        disabled={retocando}
                      />
                      <button aria-busy={retocando} type="submit" className="boton-ia" disabled={retocando}>
                        {retocando ? 'Retocando' : '✦ Retocar'}
                      </button>
                    </div>
                    {errorInstruccion && <small className="campo-error">{errorInstruccion}</small>}
                    {!errorInstruccion && historial?.retoquesRestantes != null && (
                      <small className="campo-ayuda">
                        Te quedan {historial.retoquesRestantes} retoques este mes.
                      </small>
                    )}
                  </label>
                </form>
              )}

              {historial && historial.versiones.length > 1 && (
                <div className="versiones" aria-label="Versiones de la imagen">
                  <span className="versiones-titulo">Versiones</span>
                  <div className="versiones-lista">
                    {historial.versiones.map((version) => (
                      <button
                        key={version.numero}
                        type="button"
                        className={version.actual ? 'version version-actual' : 'version'}
                        onClick={() => volverAVersion(version.numero)}
                        disabled={retocando || version.actual}
                        title={version.instruccion ?? 'Imagen original'}
                        aria-label={`Usar la versión ${version.numero}${version.instruccion ? `: ${version.instruccion}` : ' (original)'}`}
                      >
                        <img src={version.imagen} alt="" loading="lazy" decoding="async" />
                        <span>v{version.numero}</span>
                      </button>
                    ))}
                  </div>
                </div>
              )}
              {enRevision && (
                <div className="aviso aviso-revision">
                  <strong>Tu anuncio quedó en revisión.</strong> El filtro automático encontró algo que un
                  moderador debe revisar antes de que puedas publicarlo.
                  <span className="aviso-motivo">Motivo: {anuncio.motivoRevision}</span>
                </div>
              )}
              <p className={enRevision ? 'resultado-texto resultado-texto-revision' : 'resultado-texto'}>
                {anuncio.texto}
              </p>
              <div className="resultado-datos">
                <span>Tono: {NOMBRES_TONO[anuncio.tono]}</span>
                {anuncio.simulado && <span className="etiqueta-simulado">Respuesta simulada</span>}
              </div>
              <div className="resultado-acciones">
                {!enRevision && (
                  <button type="button" className="boton-primario" onClick={copiar}>
                    {copiado ? '¡Copiado!' : 'Copiar texto'}
                  </button>
                )}
                {/* HU 12: regenerar el texto con los mismos parámetros */}
                <button aria-busy={regenerando}
                  type="button"
                  className="boton-secundario"
                  onClick={regenerar}
                  disabled={cargando}
                  title="Regenerar el texto con los mismos parámetros"
                >
                  {regenerando ? '🔄 Regenerando' : '🔄 Regenerar texto'}
                </button>
              </div>
              {!enRevision && anuncio.id && (
                <div className="resultado-siguiente">
                  <p>
                    Tu anuncio ya está guardado. En <strong>Mis anuncios</strong> lo adaptas a Instagram, Facebook o
                    WhatsApp y lo publicas. Al terminar, esta pantalla queda lista para crear otro.
                  </p>
                  {irAMisAnuncios && (
                    <button type="button" className="boton-primario" onClick={terminarEIrAMisAnuncios}>
                      Terminar e ir a Mis anuncios →
                    </button>
                  )}
                </div>
              )}
            </>
          )}
        </section>
      </div>

      {generando && (
        <section className="opciones" aria-label="Creando opciones">
          {[1, 2, 3, 4].map((numero) => (
            <div key={numero} className="opcion opcion-cargando" aria-hidden="true">
              <div className="opcion-imagen" />
              <span className="opcion-linea" />
              <span className="opcion-linea opcion-linea-corta" />
            </div>
          ))}
          <p className="opciones-ayuda" role="status">
            La IA está escribiendo los textos y dibujando las imágenes... ({segundosEsperando} s)
            <br />
            {segundosEsperando < 60
              ? 'Suele tardar entre 1 y 3 minutos. No cierres esta página.'
              : 'Está tardando más de lo normal: la IA puede estar ocupada. Seguimos esperando.'}
          </p>
        </section>
      )}

      {!generando && opciones.length > 0 && (
        <section className="opciones-bloque" aria-label="Opciones de anuncio">
          <div className="opciones-cabecera">
            <h2>Elige tu opción favorita</h2>
            <p>Cada opción tiene un texto y un estilo de imagen distinto.</p>
          </div>
          {avisoFoto && (
            <p className="aviso aviso-info" role="status">
              {avisoFoto}
            </p>
          )}
          <div className="opciones">
            {opciones.map((opcion) => (
              <TarjetaOpcion key={opcion.id} opcion={opcion} eligiendoId={eligiendoId} alElegir={elegir} />
            ))}
          </div>
        </section>
      )}
    </main>
  )
}
