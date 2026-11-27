// View: página de presentación de AdBrand.AI, lo primero que ve quien entra sin sesión.
// Explica qué es, cómo funciona y cuánto cuesta, y lleva a crear la cuenta o a iniciar sesión.
import Cargando from '../../../shared/components/Cargando'
import MarcaAdbrand from '../../../shared/components/MarcaAdbrand'
import PiePagina from '../../../shared/components/PiePagina'
import Aparecer from '../../../shared/components/Aparecer'
import CarruselAnuncios from './CarruselAnuncios'
import { formatearPrecio, formatearTokens, LIMITE_GRATUITO, usePlanesPublicos } from '../viewmodels/usePlanesPublicos'
import { useNavegacionLanding } from '../viewmodels/useNavegacionLanding'
import './LandingView.css'

const PASOS = [
  { titulo: 'Cuéntanos de tu negocio', texto: 'Rubro, productos, público y tus colores. Lo llenas una sola vez.' },
  { titulo: 'La IA crea tu anuncio', texto: 'Escribe tu oferta y recibes 4 opciones con texto e imagen, listas para Instagram, Facebook y WhatsApp.' },
  { titulo: 'Revisa y programa', texto: 'Apruébalo, ponlo en tu calendario y mide cómo le va a cada campaña.' },
]

const FUNCIONES = [
  { icono: '✦', titulo: 'Anuncios con IA', texto: 'Textos e imágenes para Instagram, Facebook y WhatsApp con el tono de tu marca.' },
  { icono: '▶', titulo: 'Videos para Reels y Estados', texto: 'Convierte tu anuncio en un video corto con tu logo y tu WhatsApp.' },
  { icono: '★', titulo: 'Fechas que venden', texto: 'Navidad, Día de la Madre, Fiestas Patrias… la IA te prepara el anuncio antes de cada fecha.' },
  { icono: '◐', titulo: 'Kit de marca', texto: 'Paleta de colores, tipografías y estilo visual para que todo se vea de tu negocio.' },
  { icono: '▦', titulo: 'Calendario', texto: 'Organiza tus publicaciones por fecha y red social, sin hojas de cálculo.' },
  { icono: '↗', titulo: 'Informes', texto: 'Cuántos anuncios creaste, cuáles se aprobaron y qué campañas funcionan.' },
  { icono: '✓', titulo: 'Revisión de contenido', texto: 'Cada anuncio se revisa para que no publiques algo engañoso por error.' },
  { icono: '▢', titulo: 'Desde el celular', texto: 'Aprueba tus anuncios desde la app móvil, estés donde estés.' },
]

// Anuncios de muestra: las imágenes las creó la IA de AdBrand.AI en pruebas (no son fotos de internet).
const GALERIA = [
  { imagen: '/ejemplos/cafe.jpg', negocio: 'Cafetería', titular: 'Capuchino al 20 % de descuento', red: 'Instagram' },
  { imagen: '/ejemplos/postre-black-friday.jpg', negocio: 'Pastelería', titular: 'Black Friday: postres con café', red: 'Facebook' },
  { imagen: '/ejemplos/paneton.jpg', negocio: 'Panadería', titular: '2 panetones por S/ 35', red: 'WhatsApp' },
  { imagen: '/ejemplos/pan-ilustracion.jpg', negocio: 'Panadería', titular: '2x1 en pan de yema', red: 'Instagram' },
]

// Sirve para cualquier rubro: la IA adapta las ideas y las fechas a cada tipo de negocio.
const RUBROS = ['Panaderías', 'Cafeterías', 'Restaurantes', 'Bodegas', 'Tiendas de ropa', 'Cosméticos', 'Salones de belleza',
  'Ferreterías', 'Florerías', 'Gimnasios', 'Librerías', 'Emprendimientos por redes']

const CIFRAS = [
  { valor: '4', texto: 'opciones de anuncio cada vez que pides uno' },
  { valor: '3', texto: 'redes: Instagram, Facebook y WhatsApp' },
  { valor: '18', texto: 'fechas peruanas que venden, con ideas para tu rubro' },
  { valor: '1 min', texto: 'aprox. para tener tu anuncio listo' },
]

const PREGUNTAS = [
  {
    pregunta: '¿Necesito saber de diseño o de marketing?',
    respuesta: 'No. Cuentas qué vendes y la IA escribe el texto, arma la imagen con tus colores y te dice cuándo publicar.',
  },
  {
    pregunta: '¿Puedo usar la foto de mi producto?',
    respuesta: 'Sí. Súbela al crear el anuncio: se usa tal cual o la IA la pone en una escena (por ejemplo, tu torta en una fiesta).',
  },
  {
    pregunta: '¿Se publica solo en mis redes?',
    respuesta: 'No. Tú revisas y apruebas cada anuncio; después lo copias, lo compartes por WhatsApp o lo programas en tu calendario.',
  },
  {
    pregunta: '¿Cuánto cuesta?',
    respuesta: 'Puedes empezar gratis, sin tarjeta. Cuando necesites más anuncios al mes, eliges un plan desde S/ 29.90.',
  },
  {
    pregunta: '¿Qué pasa si pongo algo que no está permitido?',
    respuesta: 'Cada anuncio pasa por una revisión automática (promesas engañosas, productos prohibidos) para cuidarte de multas.',
  },
]

export default function LandingView({ irARegistro, irALogin, abrir }) {
  const { planes, cargando, error } = usePlanesPublicos()
  const { secciones, menuAbierto, alternarMenu, cerrarMenu, irASeccion } = useNavegacionLanding()

  return (
    <div className="landing">
      <header className={`landing-barra${menuAbierto ? ' landing-barra-abierta' : ''}`}>
        <MarcaAdbrand />
        {/* Enlaces a cada sección: bajan suave y la URL se queda en "/". */}
        <nav className="landing-secciones" aria-label="Secciones">
          {secciones.map((seccion) => (
            <button key={seccion.id} type="button" className="landing-seccion-enlace" onClick={() => irASeccion(seccion.id)}>
              {seccion.texto}
            </button>
          ))}
        </nav>
        <nav className="landing-barra-acciones" aria-label="Cuenta">
          <button type="button" className="boton-secundario" onClick={irALogin}>
            Iniciar sesión
          </button>
          <button type="button" className="boton-primario" onClick={irARegistro}>
            Crear cuenta gratis
          </button>
          <button
            type="button"
            className="landing-menu-boton"
            aria-label={menuAbierto ? 'Cerrar menú' : 'Abrir menú'}
            aria-expanded={menuAbierto}
            aria-controls="landing-menu"
            onClick={alternarMenu}
          >
            <span aria-hidden="true">{menuAbierto ? '✕' : '☰'}</span>
          </button>
        </nav>
        {menuAbierto && (
          <>
            <div className="landing-menu-fondo" onClick={cerrarMenu} aria-hidden="true" />
            <nav id="landing-menu" className="landing-menu" aria-label="Menú">
              {secciones.map((seccion) => (
                <button key={seccion.id} type="button" onClick={() => irASeccion(seccion.id)}>
                  {seccion.texto}
                  <span aria-hidden="true">→</span>
                </button>
              ))}
              <button
                type="button"
                className="boton-secundario landing-menu-login"
                onClick={() => {
                  cerrarMenu()
                  irALogin()
                }}
              >
                Iniciar sesión
              </button>
            </nav>
          </>
        )}
      </header>

      <main>
        <section className="landing-hero" aria-labelledby="landing-titulo">
          <div className="landing-hero-texto">
            <p className="landing-etiqueta">Publicidad con IA para PYMEs del Perú</p>
            <h1 id="landing-titulo">
              Anuncios que se ven profesionales, <span>hechos en minutos</span>
            </h1>
            <p>
              AdBrand.AI crea los anuncios, el kit de marca y el calendario de publicaciones de tu negocio. Sin diseñador y
              sin agencia.
            </p>
            <div className="landing-hero-acciones">
              <button type="button" className="boton-primario landing-boton-grande" onClick={irARegistro}>
                Crear cuenta gratis
              </button>
              <button type="button" className="boton-enlace" onClick={irALogin}>
                Ya tengo cuenta
              </button>
            </div>
            <small>Plan gratuito para empezar. No pedimos tarjeta.</small>
          </div>

          {/* Carrusel de ejemplos de anuncios (avanza cada 5 s, se pausa al pasar el mouse o tocar). */}
          <CarruselAnuncios />
        </section>

        <Aparecer as="section" className="landing-seccion" aria-labelledby="landing-pasos">
          <h2 id="landing-pasos">Cómo funciona</h2>
          <ol className="landing-pasos">
            {PASOS.map((paso, indice) => (
              <li key={paso.titulo} className="tarjeta">
                <span className="landing-paso-numero">{indice + 1}</span>
                <h3>{paso.titulo}</h3>
                <p>{paso.texto}</p>
              </li>
            ))}
          </ol>
        </Aparecer>

        <Aparecer as="section" className="landing-seccion" aria-labelledby="landing-galeria">
          <h2 id="landing-galeria">Anuncios hechos con AdBrand.AI</h2>
          <p className="landing-subtitulo">Imágenes creadas por nuestra IA en segundos, con el texto y la marca de cada negocio.</p>
          <ul className="landing-galeria">
            {GALERIA.map((ejemplo) => (
              <li key={ejemplo.imagen} className="landing-galeria-item">
                <img src={ejemplo.imagen} alt={`Anuncio de ejemplo: ${ejemplo.titular}`} loading="lazy" decoding="async" />
                <div className="landing-galeria-texto">
                  <span>{ejemplo.negocio} · {ejemplo.red}</span>
                  <strong>{ejemplo.titular}</strong>
                </div>
              </li>
            ))}
          </ul>
        </Aparecer>

        <Aparecer as="section" className="landing-seccion landing-cifras" aria-label="AdBrand.AI en números">
          <ul>
            {CIFRAS.map((cifra) => (
              <li key={cifra.texto}>
                <strong>{cifra.valor}</strong>
                <span>{cifra.texto}</span>
              </li>
            ))}
          </ul>
        </Aparecer>

        <Aparecer as="section" className="landing-seccion landing-funciones-seccion" aria-labelledby="landing-funciones">
          <h2 id="landing-funciones">Todo lo que tu negocio necesita para publicar</h2>
          <ul className="landing-funciones">
            {FUNCIONES.map((funcion) => (
              <li key={funcion.titulo}>
                <span className="landing-funcion-icono" aria-hidden="true">
                  {funcion.icono}
                </span>
                <h3>{funcion.titulo}</h3>
                <p>{funcion.texto}</p>
              </li>
            ))}
          </ul>
        </Aparecer>

        <Aparecer as="section" className="landing-seccion" aria-labelledby="landing-rubros">
          <h2 id="landing-rubros">Para cualquier tipo de negocio</h2>
          <p className="landing-subtitulo">La IA adapta las ideas, el tono y las fechas especiales a tu rubro.</p>
          <ul className="landing-rubros">
            {RUBROS.map((rubro) => (
              <li key={rubro}>{rubro}</li>
            ))}
          </ul>
        </Aparecer>

        <Aparecer as="section" className="landing-seccion" aria-labelledby="landing-planes">
          <h2 id="landing-planes">Planes</h2>
          <p className="landing-subtitulo">Empieza gratis y cambia de plan cuando tu negocio crezca. Precios en soles.</p>
          <ul className="landing-planes">
            <li className="tarjeta">
              <h3>Gratuito</h3>
              <p className="landing-precio">S/ 0</p>
              <p>{formatearTokens(LIMITE_GRATUITO)} tokens de IA al mes para probar la plataforma.</p>
            </li>
            {planes.map((plan) => (
              <li key={plan.id} className="tarjeta">
                <h3>{plan.nombre}</h3>
                <p className="landing-precio">
                  {formatearPrecio(plan.precio)} <small>/ mes</small>
                </p>
                {/* La descripción del plan ya menciona sus tokens; si no tiene, se muestran los tokens. */}
                <p>{plan.descripcion || `${formatearTokens(plan.limiteTokens)} tokens de IA al mes.`}</p>
              </li>
            ))}
          </ul>
          {cargando && <Cargando texto="Cargando planes…" filas={3} />}
          {error && <p className="landing-nota">Los planes de pago se ven al crear tu cuenta.</p>}
        </Aparecer>

        <Aparecer as="section" className="landing-seccion" aria-labelledby="landing-preguntas">
          <h2 id="landing-preguntas">Preguntas frecuentes</h2>
          <div className="landing-preguntas">
            {PREGUNTAS.map((item) => (
              <details key={item.pregunta} className="tarjeta">
                <summary>{item.pregunta}</summary>
                <p>{item.respuesta}</p>
              </details>
            ))}
          </div>
        </Aparecer>

        <Aparecer as="section" className="landing-cierre" aria-labelledby="landing-cierre">
          <h2 id="landing-cierre">Tu próximo anuncio está a unos minutos</h2>
          <button type="button" className="boton-primario landing-boton-grande" onClick={irARegistro}>
            Crear cuenta gratis
          </button>
        </Aparecer>
      </main>

      <PiePagina abrir={abrir} />
    </div>
  )
}
