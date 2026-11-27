// View: pantalla de Inicio de la PYME con tarjetas resumen. La lógica está en useInicio.
// Cada tarjeta lleva a su pantalla con "alAbrir".
import AnunciosAutoAviso from './AnunciosAutoAviso'
import { useInicio } from '../viewmodels/useInicio'
import './InicioView.css'

const REDES = { INSTAGRAM: 'Instagram', FACEBOOK: 'Facebook', WHATSAPP: 'WhatsApp' }
const FORMATO_DIA = new Intl.DateTimeFormat('es-PE', { weekday: 'short', day: 'numeric', month: 'short' })

const TOKENS = new Intl.NumberFormat('es-PE')

// Consumo de tokens de IA del mes frente al límite: barra que se pone ámbar al acercarse y roja al agotarse.
function ConsumoDelMes({ consumo }) {
  const nombrePlan =
    consumo.origen === 'PLAN' ? `Plan ${consumo.plan}` : consumo.origen === 'GRATUITO' ? 'Plan gratuito' : 'Límite especial'
  const estado = consumo.agotado ? 'agotado' : consumo.enAlerta ? 'alerta' : 'normal'
  return (
    <div className="inicio-consumo">
      <span className="inicio-consumo-plan">{nombrePlan}</span>
      <div
        className={`inicio-consumo-barra inicio-consumo-${estado}`}
        role="progressbar"
        aria-label="Tokens de IA usados este mes"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={consumo.porcentaje}
      >
        <span style={{ width: `${Math.max(consumo.porcentaje, 2)}%` }} />
      </div>
      <p className="inicio-nota">
        {TOKENS.format(consumo.tokensUsados)} de {TOKENS.format(consumo.limite)} tokens de IA este mes ({consumo.porcentaje} %).
        {consumo.agotado && ' Llegaste al límite: mejora tu plan para seguir creando.'}
        {!consumo.agotado && consumo.enAlerta && ' Te estás acercando al límite.'}
      </p>
    </div>
  )
}

function formatearDia(fecha) {
  const [anio, mes, dia] = fecha.split('-').map(Number)
  return FORMATO_DIA.format(new Date(anio, mes - 1, dia))
}

function Tarjeta({ titulo, estado, accion, alAbrir, children }) {
  return (
    <section className="tarjeta inicio-tarjeta" aria-label={titulo}>
      <div className="inicio-tarjeta-cabecera">
        <h2>{titulo}</h2>
        {accion && (
          <button type="button" className="inicio-enlace" onClick={alAbrir}>
            {accion} →
          </button>
        )}
      </div>
      {estado.cargando && (
        <div className="inicio-cargando" aria-hidden="true">
          <span />
          <span />
        </div>
      )}
      {estado.error && <p className="inicio-vacio">No se pudo cargar. Intenta con "Actualizar".</p>}
      {!estado.cargando && !estado.error && children}
    </section>
  )
}

export default function InicioView({ empresa, alAbrir }) {
  const { tarjetas, recargar } = useInicio()
  const { perfil, anuncios, kit, calendario, consumo } = tarjetas
  const faltaPerfil = !perfil.cargando && !perfil.error && !perfil.datos

  return (
    <main className="pagina pagina-inicio">
      <header className="inicio-bienvenida">
        <div>
          <span className="inicio-kicker">TU PANEL</span>
          <h1>Hola, {empresa ?? 'bienvenido'}</h1>
          <p>Así va tu marca hoy. Crea un anuncio nuevo o revisa lo que tienes programado.</p>
        </div>
        <div className="inicio-bienvenida-acciones">
          <button type="button" className="boton-secundario" onClick={recargar}>
            Actualizar
          </button>
        </div>
      </header>

      {/* Accesos rápidos grandes a lo que más se usa. Crear anuncio va en el color de la IA. */}
      <nav className="inicio-accesos" aria-label="Accesos rápidos">
        <button type="button" className="inicio-acceso inicio-acceso-ia" onClick={() => alAbrir('anuncio')}>
          <span className="inicio-acceso-icono" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M12 3l1.8 4.9L19 9.7l-4.9 1.8L12 16.5l-1.8-5L5 9.7l5.2-1.8L12 3z" />
              <path d="M19 15l.8 2.2L22 18l-2.2.8L19 21l-.8-2.2L16 18l2.2-.8L19 15z" />
            </svg>
          </span>
          <span className="inicio-acceso-texto">
            <strong>Crear anuncio</strong>
            <small>La IA te propone 4 opciones con imagen.</small>
          </span>
          <span className="inicio-acceso-flecha" aria-hidden="true">→</span>
        </button>
        <button type="button" className="inicio-acceso" onClick={() => alAbrir('kit')}>
          <span className="inicio-acceso-icono" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M12 3a9 9 0 1 0 0 18c1.1 0 1.6-.8 1.6-1.6 0-.5-.2-.9-.5-1.2-.3-.3-.5-.7-.5-1.2 0-.9.7-1.6 1.6-1.6H16a5 5 0 0 0 5-5C21 6.6 17 3 12 3z" />
              <circle cx="7.5" cy="11" r="1" />
              <circle cx="10.5" cy="7.5" r="1" />
              <circle cx="15" cy="7.5" r="1" />
            </svg>
          </span>
          <span className="inicio-acceso-texto">
            <strong>Kit de marca</strong>
            <small>Tu logo, tus colores y tu eslogan en un solo lugar.</small>
          </span>
          <span className="inicio-acceso-flecha" aria-hidden="true">→</span>
        </button>
      </nav>

      {faltaPerfil && (
        <div className="aviso aviso-con-accion inicio-aviso">
          <span>Completa el perfil de tu negocio para que la IA escriba con tu tono y tu rubro.</span>
          <button type="button" className="boton-secundario" onClick={() => alAbrir('perfil')}>
            Completar mi perfil
          </button>
        </div>
      )}

      {/* Para descubrir los anuncios automáticos (solo si están apagados). */}
      <AnunciosAutoAviso alAbrirCalendario={() => alAbrir('calendario')} />

      <div className="inicio-tarjetas">
        <Tarjeta titulo="Tus anuncios" estado={anuncios} accion="Ver informes" alAbrir={() => alAbrir('informes')}>
          {anuncios.datos && (
            <>
              <div className="inicio-cifras">
                <div>
                  <strong>{anuncios.datos.total}</strong>
                  <span>creados</span>
                </div>
                <div>
                  <strong className="inicio-ok">{anuncios.datos.aprobados}</strong>
                  <span>aprobados</span>
                </div>
                <div>
                  <strong className="inicio-atencion">{anuncios.datos.enRevision}</strong>
                  <span>en revisión</span>
                </div>
              </div>
              {anuncios.datos.ultimo ? (
                <p className="inicio-nota">
                  Último: <b>{anuncios.datos.ultimo.oferta}</b> ({REDES[anuncios.datos.ultimo.redSocial] ?? anuncios.datos.ultimo.redSocial})
                </p>
              ) : (
                <p className="inicio-vacio">Todavía no creaste anuncios.</p>
              )}
            </>
          )}
        </Tarjeta>

        <Tarjeta titulo="Tu kit de marca" estado={kit} accion={kit.datos ? 'Editar kit' : 'Crear kit'} alAbrir={() => alAbrir('kit')}>
          {kit.datos ? (
            <>
              <div className="inicio-colores" aria-label="Colores de tu marca">
                {kit.datos.colores.map((color) => (
                  <span key={color.hex} className="inicio-color" style={{ backgroundColor: color.hex }} title={`${color.nombre ?? ''} ${color.hex}`} />
                ))}
              </div>
              <p className="inicio-nota">{kit.datos.nombre}</p>
            </>
          ) : (
            <p className="inicio-vacio">Aún no tienes kit de marca. La IA te propone logo, colores y tipografías.</p>
          )}
        </Tarjeta>

        <Tarjeta titulo="Próximas publicaciones" estado={calendario} accion="Ir al calendario" alAbrir={() => alAbrir('calendario')}>
          {calendario.datos?.length ? (
            <ul className="inicio-publicaciones">
              {calendario.datos.map((publicacion) => (
                <li key={publicacion.id}>
                  <span
                    className="inicio-punto"
                    style={{ backgroundColor: publicacion.campanaColor ?? 'var(--primary)' }}
                    aria-hidden="true"
                  />
                  <span className="inicio-publicacion-dia">{formatearDia(publicacion.fecha)}</span>
                  <span className="inicio-publicacion-titulo">{publicacion.titulo}</span>
                  <span className="inicio-publicacion-red">{REDES[publicacion.redSocial] ?? publicacion.redSocial}</span>
                </li>
              ))}
            </ul>
          ) : (
            <p className="inicio-vacio">No tienes publicaciones programadas. Programa la primera en el calendario.</p>
          )}
        </Tarjeta>

        <Tarjeta
          titulo="Tu plan y consumo de IA"
          estado={consumo}
          accion={consumo.datos?.origen === 'PLAN' ? 'Ver planes' : 'Mejorar plan'}
          alAbrir={() => alAbrir('planes')}
        >
          {consumo.datos && <ConsumoDelMes consumo={consumo.datos} />}
        </Tarjeta>
      </div>
    </main>
  )
}
