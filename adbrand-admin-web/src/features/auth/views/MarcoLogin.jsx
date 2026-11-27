// View: marco del inicio de sesión y de "¿Olvidaste tu contraseña?" del panel.
// A la izquierda la marca (logo, frase y lo que se hace en el panel); a la derecha la tarjeta del formulario.
// En pantallas de menos de 900 px la marca queda como una franja arriba (ver LoginView.css). Solo es diseño.
import { IconoAdbrand, SLOGAN } from '../../../shared/components/MarcaAdbrand'

export const FRASE_PANEL = 'El panel que cuida la calidad de AdBrand.AI'

function IconoEscudo() {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d="M12 3l8 3v6c0 4.5-3.4 8.3-8 9-4.6-.7-8-4.5-8-9V6l8-3z" />
      <path d="M8.5 12l2.5 2.5 4.5-5" />
    </svg>
  )
}

function IconoEmpresas() {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d="M3 21h18M5 21V7l7-4 7 4v14" />
      <path d="M9 21v-5h6v5M9 10h.01M15 10h.01" />
    </svg>
  )
}

function IconoLista() {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <rect x="4" y="3" width="16" height="18" rx="2" />
      <path d="M8 8h8M8 12h8M8 16h5" />
    </svg>
  )
}

const TAREAS = [
  { icono: IconoEscudo, texto: 'Revisa y modera los anuncios.' },
  { icono: IconoEmpresas, texto: 'Gestiona empresas, planes y pagos.' },
  { icono: IconoLista, texto: 'Cada acción queda en la auditoría.' },
]

export default function MarcoLogin({ children }) {
  return (
    <div className="login-split">
      <aside className="login-panel-marca">
        {/* Formas suaves de fondo; quietas con "reducir movimiento". */}
        <div className="login-formas" aria-hidden="true">
          <span />
          <span />
        </div>

        <div className="login-panel-contenido">
          <p className="login-panel-logo">
            <IconoAdbrand tamano={40} />
            <span>
              AdBrand<b>.AI</b>
            </span>
            <small>Admin</small>
          </p>
          <p className="login-slogan">{SLOGAN}</p>
          <h2 className="login-frase">{FRASE_PANEL}</h2>
          <ul className="login-tareas">
            {TAREAS.map(({ icono: Icono, texto }) => (
              <li key={texto}>
                <span className="login-tarea-icono">
                  <Icono />
                </span>
                {texto}
              </li>
            ))}
          </ul>
        </div>
      </aside>

      <main className="login">{children}</main>
    </div>
  )
}
