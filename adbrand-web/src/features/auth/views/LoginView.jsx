// View: formulario de inicio de sesión (HU-22). La lógica está en useLogin.
import InputContrasena from '../../../shared/components/InputContrasena'
import Aviso from '../../../shared/components/Aviso'
import { useLogin } from '../viewmodels/useLogin'
import CampoAuth from './CampoAuth'
import './Auth.css'
import { SLOGAN } from '../../../shared/components/MarcaAdbrand'

export default function LoginView({ aviso, irARegistro, irARecuperar, irAInicio, irAVerificar }) {
  const { formulario, errores, mensaje, enviando, cambiarCampo, enviar } = useLogin(aviso, irAVerificar)

  function alEnviar(evento) {
    evento.preventDefault()
    enviar()
  }

  return (
    <main className="pagina pagina-auth">
      {irAInicio && (
        <button type="button" className="boton-enlace auth-volver" onClick={irAInicio}>
          ← Volver al inicio
        </button>
      )}
      <p className="auth-marca">
        AdBrand<b>.AI</b>
      </p>
      <p className="auth-slogan">{SLOGAN}</p>
      <header className="pagina-cabecera">
        <h1>Inicia sesión</h1>
        <p>Entra con el correo y la contraseña de tu empresa.</p>
      </header>

      <Aviso mensaje={mensaje} />

      <form className="tarjeta formulario" onSubmit={alEnviar} noValidate>
        <CampoAuth etiqueta="Correo" error={errores.correo}>
          <input
            type="email"
            value={formulario.correo}
            maxLength={150}
            placeholder="Ej.: rosa@panaderia.pe"
            autoComplete="email"
            onChange={(e) => cambiarCampo('correo', e.target.value)}
          />
        </CampoAuth>

        <CampoAuth etiqueta="Contraseña" error={errores.contrasena}>
          <InputContrasena
            value={formulario.contrasena}
            maxLength={72}
            autoComplete="current-password"
            onChange={(e) => cambiarCampo('contrasena', e.target.value)}
          />
        </CampoAuth>

        <button className="boton-primario" type="submit" disabled={enviando}>
          {enviando ? 'Entrando...' : 'Iniciar sesión'}
        </button>
      </form>

      <div className="auth-enlaces">
        {irARecuperar && (
          <button type="button" className="boton-enlace" onClick={irARecuperar}>
            ¿Olvidaste tu contraseña?
          </button>
        )}
        {irARegistro && (
          <button type="button" className="boton-enlace" onClick={irARegistro}>
            Crear una cuenta
          </button>
        )}
      </div>
    </main>
  )
}
