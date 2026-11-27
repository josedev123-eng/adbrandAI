// View: "Listo para publicar". El texto con hashtags para copiar, compartir por WhatsApp y el afiche con QR.
import { useState } from "react";
import { useListoParaPublicar } from "../viewmodels/useListoParaPublicar";
import ImagenConMarca from "./ImagenConMarca";
import VideoConIa from "./VideoConIa";
import { REDES } from "../models/anunciosApi";
import "./ListoParaPublicar.css";
import IconoCandado, { IncluidoEnPlan } from '../../../shared/components/IconoCandado'

// HU 64: "Tu oferta, sin multas". Lo que conviene corregir según las reglas de publicidad (INDECOPI),
// con campos para completar hasta cuándo vale y cuántas unidades hay; se agregan solos al texto.
function RevisionLegal({ observaciones, condiciones, alCambiar, vigenciaSugerida }) {
  // Si el anuncio está en el calendario, su fecha ya se usó: no se vuelve a pedir (se puede cambiar).
  const [cambiarFecha, setCambiarFecha] = useState(false)
  const delCalendario = Boolean(vigenciaSugerida) && condiciones.hasta === vigenciaSugerida
  if (observaciones.length === 0) {
    return (
      <p className="publicar-legal-ok">
        ✓ Tu anuncio cumple las reglas básicas de publicidad de promociones.
      </p>
    );
  }
  const pideFecha = observaciones.some((o) => o.codigo === "FALTA_VIGENCIA");
  const pideStock = observaciones.some((o) => o.codigo === "FALTA_STOCK");
  const completo =
    (!pideFecha || condiciones.hasta) && (!pideStock || condiciones.stock);
  return (
    <details className="publicar-legal" role="note">
      <summary>
        {completo ? "✓" : "ⓘ"} Tu oferta, sin multas:{" "}
        {completo
          ? "listo, las condiciones van en el texto y en la imagen."
          : `${observaciones.length} ${observaciones.length === 1 ? "sugerencia" : "sugerencias"} de INDECOPI`}
      </summary>
      <ul>
        {observaciones.map((o) => (
          <li key={o.codigo}>
            <b>{o.titulo}.</b> {o.detalle}
          </li>
        ))}
      </ul>
      {(pideFecha || pideStock) && (
        <div className="publicar-legal-campos">
          {pideFecha && delCalendario && !cambiarFecha && (
            <p className="publicar-legal-sugerida">
              Válido hasta el {condiciones.hasta.split('-').reverse().join('/')} (de tu calendario).{' '}
              <button type="button" className="boton-enlace" onClick={() => setCambiarFecha(true)}>
                Cambiar
              </button>
            </p>
          )}
          {pideFecha && (!delCalendario || cambiarFecha) && (
            <label className="campo">
              <span>Válido hasta</span>
              <input
                type="date"
                value={condiciones.hasta}
                onChange={(e) => alCambiar("hasta", e.target.value)}
              />
            </label>
          )}
          {pideStock && (
            <label className="campo">
              <span>Unidades disponibles</span>
              <input
                type="number"
                min="1"
                inputMode="numeric"
                placeholder="Ej.: 50"
                value={condiciones.stock}
                onChange={(e) => alCambiar("stock", e.target.value)}
              />
            </label>
          )}
        </div>
      )}
      <small>
        Se agregan solas al texto y, en letra chica, abajo de la imagen. Son
        recomendaciones, no una asesoría legal.
      </small>
    </details>
  );
}

// WhatsApp deja mandar texto a un chat con un enlace, pero el estado necesita la imagen: por eso son dos caminos
// distintos detrás de un solo botón.
function CompartirWhatsapp({ alChat, alEstado, subiendoEstado }) {
  const [abierto, setAbierto] = useState(false)
  if (subiendoEstado) {
    return (
      <button type="button" className="boton-whatsapp" disabled>
        Preparando tu estado…
      </button>
    )
  }
  if (!abierto) {
    return (
      <button type="button" className="boton-whatsapp" aria-expanded="false" onClick={() => setAbierto(true)}>
        Compartir por WhatsApp
      </button>
    )
  }
  return (
    <div className="whatsapp-opciones" role="group" aria-label="¿A dónde lo compartes?">
      <button
        type="button"
        className="boton-whatsapp"
        onClick={() => {
          setAbierto(false)
          alChat()
        }}
      >
        💬 A un chat o grupo
      </button>
      <button
        type="button"
        className="boton-whatsapp"
        onClick={() => {
          setAbierto(false)
          alEstado()
        }}
      >
        ⭕ A mi estado
      </button>
      <button type="button" className="boton-enlace" onClick={() => setAbierto(false)}>
        Cancelar
      </button>
    </div>
  )
}

// "irAMiCuenta" lleva a poner el celular si falta. El afiche y la imagen usan el logo, los colores y el eslogan del kit.
// "irAPlanes": con el plan gratis el video sale con candado y lleva a Planes.
// "redSocial": la imagen se abre en el formato de esa red (vertical para los Estados de WhatsApp).
export default function ListoParaPublicar({
  anuncioId,
  redSocial,
  irAMiCuenta,
  irAPlanes,
}) {
  const {
    cerrar,
    publicacion,
    cambiarRed,
    textoFinal,
    condiciones,
    cambiarCondicion,
    cargando,
    error,
    copiado,
    abrir,
    copiar,
    compartirWhatsapp,
    imprimirAfiche,
    creandoVideo,
    descargarVideo,
    subiendoEstado,
    avisoEstado,
    subirAEstado,
  } = useListoParaPublicar(anuncioId);

  if (!publicacion) {
    return (
      <div className="publicar">
        <button
          type="button"
          className="boton-primario"
          onClick={abrir}
          disabled={cargando}
        >
          {cargando ? "Preparando…" : "📣 Listo para publicar"}
        </button>
        {error && <p className="campo-error">{error}</p>}
      </div>
    );
  }

  return (
    <section
      className="publicar publicar-abierto"
      aria-label="Listo para publicar"
    >
      <div className="publicar-cabecera">
        <h3>Listo para publicar</h3>
        <button type="button" className="publicar-cerrar" onClick={cerrar} aria-label="Cerrar Listo para publicar">
          ×
        </button>
      </div>
      {/* HU 61: la imagen final con el logo, los colores y el eslogan del kit de marca. */}
      {/* HU 10: el anuncio ya viene escrito para cada red; cambiar no gasta tokens. */}
      {publicacion.redes?.length > 1 && (
        <div className="publicar-redes" role="group" aria-label="Red social">
          {REDES.filter((red) => publicacion.redes.includes(red.valor)).map((red) => (
            <button
              key={red.valor}
              type="button"
              className={publicacion.red === red.valor ? 'publicar-red publicar-red-activa' : 'publicar-red'}
              aria-pressed={publicacion.red === red.valor}
              onClick={() => cambiarRed(red.valor)}
            >
              {red.nombre}
            </button>
          ))}
        </div>
      )}
      <ImagenConMarca
        key={publicacion.red ?? redSocial}
        anuncioId={anuncioId}
        texto={textoFinal}
        condiciones={condiciones}
        formatoInicial={REDES.find((red) => red.valor === (publicacion.red ?? redSocial))?.formato}
      />
      <RevisionLegal
        observaciones={publicacion.observaciones ?? []}
        condiciones={condiciones}
        alCambiar={cambiarCondicion}
        vigenciaSugerida={publicacion.vigenciaSugerida}
      />
      <pre className="publicar-texto">{textoFinal}</pre>
      <ul className="publicar-hashtags" aria-label="Hashtags">
        {publicacion.hashtags.map((h) => (
          <li key={h}>{h}</li>
        ))}
      </ul>
      {/* Botones agrupados por lo que hace el dueño, todos del mismo tamaño dentro de cada grupo. */}
      <section className="publicar-grupo" aria-label="Compartir">
        <h4>Compartir</h4>
        <div className="publicar-acciones">
          <button type="button" className="boton-primario" onClick={copiar}>
            {copiado ? "¡Copiado!" : "Copiar texto con hashtags"}
          </button>
          {/* Un solo botón de WhatsApp que pregunta a dónde: a un chat (texto) o a tu estado (imagen vertical). */}
          <CompartirWhatsapp
            alChat={compartirWhatsapp}
            alEstado={subirAEstado}
            subiendoEstado={subiendoEstado}
          />
        </div>
      </section>
      <section className="publicar-grupo" aria-label="Video">
        <h4>Video para Reels y Estados</h4>
        <div className="publicar-videos">
          <div className="video-opcion">
          {publicacion.videoDisponible === false ? (
            <button
              type="button"
              className="boton-secundario boton-bloqueado"
              onClick={irAPlanes}
              disabled={!irAPlanes}
              title="El video para Reels y Estados está en los planes de pago"
            >
              <IconoCandado /> Video con plantilla · <span>Disponible en planes de pago · Mejorar plan</span>
            </button>
          ) : (
            <>
            <IncluidoEnPlan />
            <button
              type="button"
              className="boton-ia"
              onClick={descargarVideo}
              disabled={creandoVideo}
            >
              {creandoVideo ? "🎬 Creando tu video…" : "🎬 Video con plantilla"}
            </button>
            </>
          )}
          </div>
          {/* HU 66: la IA anima la foto del anuncio (Premium). */}
          <VideoConIa anuncioId={anuncioId} irAPlanes={irAPlanes} />
        </div>
      </section>
      {publicacion.tieneWhatsapp && (
        <section className="publicar-grupo" aria-label="Para tu local">
          <h4>Para tu local</h4>
          <div className="publicar-acciones">
            <button
              type="button"
              className="boton-secundario"
              onClick={imprimirAfiche}
            >
              🖨 Afiche con QR para tu local
            </button>
          </div>
        </section>
      )}
      {!publicacion.tieneWhatsapp && (
        <p className="publicar-nota">
          Agrega tu celular en{" "}
          {irAMiCuenta ? (
            <button
              type="button"
              className="boton-enlace"
              onClick={irAMiCuenta}
            >
              Mi Cuenta
            </button>
          ) : (
            "Mi Cuenta"
          )}{" "}
          y tus anuncios llevarán un enlace para que te pidan por WhatsApp, y
          podrás imprimir un afiche con QR.
        </p>
      )}
      {creandoVideo && (
        <p className="publicar-ayuda">
          Armando tu video de 8 segundos con tu marca… suele tardar menos de
          medio minuto.
        </p>
      )}
      {avisoEstado && (
        <p className="publicar-nota" role="status">
          {avisoEstado}
        </p>
      )}
      {error && <p className="campo-error">{error}</p>}
    </section>
  );
}
