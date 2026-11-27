// View: marco de las pantallas de cuenta (iniciar sesión, crear cuenta, recuperar y verificar).
// A la izquierda la marca (logo, frase de valor y beneficios); a la derecha el formulario.
// En pantallas de menos de 900 px la marca queda como una franja arriba (ver Auth.css).
// Solo es diseño: no tiene lógica, cada pantalla sigue usando su viewmodel.
import { IconoAdbrand, SLOGAN } from '../../../shared/components/MarcaAdbrand'

export const FRASE_DE_VALOR = 'Tu marca y tus anuncios listos con IA en minutos'

function IconoPaleta() {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d="M12 3a9 9 0 1 0 0 18c1.1 0 1.6-.8 1.6-1.6 0-.5-.2-.9-.5-1.2-.3-.3-.5-.7-.5-1.2 0-.9.7-1.6 1.6-1.6H16a5 5 0 0 0 5-5C21 6.6 17 3 12 3z" />
      <circle cx="7.5" cy="11" r="1" />
      <circle cx="10.5" cy="7.5" r="1" />
      <circle cx="15" cy="7.5" r="1" />
    </svg>
  )
}

function IconoChispa() {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d="M12 3l1.8 4.9L19 9.7l-4.9 1.8L12 16.5l-1.8-5L5 9.7l5.2-1.8L12 3z" />
      <path d="M19 15l.8 2.2L22 18l-2.2.8L19 21l-.8-2.2L16 18l2.2-.8L19 15z" />
    </svg>
  )
}

function IconoCalendario() {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <rect x="3" y="5" width="18" height="16" rx="2" />
      <path d="M16 3v4M8 3v4M3 10h18" />
      <path d="M8.5 15l2 2 4-4" />
    </svg>
  )
}

const BENEFICIOS = [
  { icono: IconoPaleta, texto: 'Tu kit de marca: logo, colores y eslogan.' },
  { icono: IconoChispa, texto: '4 opciones de anuncio listas para tus redes.' },
  { icono: IconoCalendario, texto: 'Programa tus publicaciones en el calendario.' },
]

export default function MarcoAuth({ children }) {
  return (
    <div className="auth-split">
      <aside className="auth-panel-marca">
        {/* Formas suaves que se mueven de fondo; se quedan quietas con "reducir movimiento". */}
        <div className="auth-formas" aria-hidden="true">
          <span />
          <span />
          <span />
        </div>

        <div className="auth-panel-contenido">
          <p className="auth-panel-logo">
            <IconoAdbrand tamano={40} />
            <span>
              AdBrand<b>.AI</b>
            </span>
          </p>
          <p className="auth-slogan">{SLOGAN}</p>
          <h2 className="auth-frase">{FRASE_DE_VALOR}</h2>
          <ul className="auth-beneficios">
            {BENEFICIOS.map(({ icono: Icono, texto }) => (
              <li key={texto}>
                <span className="auth-beneficio-icono">
                  <Icono />
                </span>
                {texto}
              </li>
            ))}
          </ul>
        </div>
      </aside>

      <main className="pagina pagina-auth">{children}</main>
    </div>
  )
}
