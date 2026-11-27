// View: muestra los planes de suscripción y deja elegir cómo pagarlos (HU 25 a 27).
// La lógica de carga está en usePlanes; la de cada formulario, en su viewmodel.
import Cargando from '../../../shared/components/Cargando'
import { useState } from 'react'
import { conMiles, NUMERO, ventajasDe } from '../models/formatoPlanes'
import { usePlanes } from '../viewmodels/usePlanes'
import ConfirmacionPagoView from './ConfirmacionPagoView'
import PagoConTarjetaView from './PagoConTarjetaView'
import PagoConYapeView from './PagoConYapeView'
import './pagoComun.css'
import './PlanesView.css'

const SOLES = new Intl.NumberFormat('es-PE', { style: 'currency', currency: 'PEN' })

// "irAMiCuenta": el enlace "Ver tu uso en Mi Cuenta" del aviso del plan actual.
export default function PlanesView({ irAMiCuenta }) {
  const { planes, cargando, error, planActual, marcarPlanComprado } = usePlanes()
  const [planElegido, setPlanElegido] = useState(null)
  const [metodo, setMetodo] = useState(null)
  const [pago, setPago] = useState(null)

  // Pago confirmado: el plan comprado queda marcado como "Tu plan actual" al volver a la lista.
  function alPagar(pagoHecho) {
    if (planElegido) marcarPlanComprado(planElegido.nombre)
    setPago(pagoHecho)
  }

  function reiniciar() {
    setPago(null)
    setMetodo(null)
    setPlanElegido(null)
  }

  if (pago) {
    return <ConfirmacionPagoView pago={pago} alVolver={reiniciar} />
  }

  if (planElegido && metodo === 'TARJETA') {
    return <PagoConTarjetaView plan={planElegido} alPagar={alPagar} alVolver={() => setMetodo(null)} />
  }

  if (planElegido && metodo === 'YAPE') {
    return <PagoConYapeView plan={planElegido} alConfirmar={alPagar} alVolver={() => setMetodo(null)} />
  }

  if (cargando) {
    return (
      <main className="pagina">
        <Cargando texto="Cargando planes…" filas={4} />
      </main>
    )
  }

  return (
    <main className="pagina">
      <header className="pagina-cabecera">
        <h1>Planes de suscripción</h1>
        <p>Elige el plan que mejor se adapte a tu negocio. Puedes cambiarlo cuando quieras.</p>
      </header>

      {error && <p className="aviso aviso-error">{error}</p>}

      {planActual && (
        <p className="aviso aviso-info plan-actual-aviso">
          Tu plan actual: <b>{planActual.gratuito ? 'Gratuito' : planActual.nombre}</b>
          {planActual.limite ? ` · ${NUMERO.format(planActual.limite)} tokens de IA al mes` : ''}
          {irAMiCuenta && (
            <>
              {' · '}
              <button type="button" className="boton-enlace" onClick={irAMiCuenta}>
                Ver tu uso en Mi Cuenta
              </button>
            </>
          )}
        </p>
      )}

      <section className="planes-grid">
        {planes.map((plan) => (
          <article
            key={plan.id}
            className={planActual?.nombre === plan.nombre ? 'tarjeta plan-tarjeta plan-tarjeta-actual' : 'tarjeta plan-tarjeta'}
          >
            <h2 className="plan-nombre">
              {plan.nombre}
              {planActual?.nombre === plan.nombre && <span className="plan-actual-etiqueta">Tu plan actual</span>}
            </h2>
            <p className="plan-precio">
              {SOLES.format(plan.precio)}
              <span> / mes</span>
            </p>
            <p className="plan-descripcion">{conMiles(plan.descripcion)}</p>
            {/* Qué trae el plan, empezando por cuántos anuncios alcanzan. */}
            <ul className="plan-ventajas" aria-label={`Ventajas del plan ${plan.nombre}`}>
              {ventajasDe(plan).map((ventaja) => (
                <li key={ventaja}>{ventaja}</li>
              ))}
            </ul>
            <div className="plan-acciones">
              <button
                type="button"
                className="boton-primario"
                onClick={() => {
                  setPlanElegido(plan)
                  setMetodo('TARJETA')
                }}
              >
                Pagar con tarjeta
              </button>
              <button
                type="button"
                className="boton-secundario"
                onClick={() => {
                  setPlanElegido(plan)
                  setMetodo('YAPE')
                }}
              >
                Pagar con Yape
              </button>
            </div>
          </article>
        ))}
      </section>
    </main>
  )
}
