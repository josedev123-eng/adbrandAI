// View: panel del administrador técnico con los tokens de IA que gasta cada empresa (HU-17).
// La lógica (pedir los datos y refrescar cada 30 segundos) está en useConsumoTokens.
// HU-19: si una empresa llega al porcentaje de aviso de su límite mensual, aparece una alerta arriba de la tabla.
import { formatearFecha, formatearMes, formatearPorcentaje, formatearTokens } from '../models/tokensApi'
import { useConsumoTokens } from '../viewmodels/useConsumoTokens'
import './ConsumoTokensView.css'
import Cargando from '../../../shared/components/Cargando'
import SinResultados from '../../../shared/components/SinResultados'

function AlertasConsumo({ alertas, alRevisar }) {
  if (!alertas?.length) return null
  // Si alguna ya pasó el 100 % se pinta como error; si no, como advertencia.
  const excedida = alertas.some((alerta) => alerta.porcentaje >= 100)
  return (
    <div className={`consumo-alertas ${excedida ? 'consumo-alertas-excedida' : ''}`} role="alert">
      <div className="consumo-alertas-cabecera">
        <strong>Consumo cerca del límite mensual</strong>
        {alertas.length > 1 && (
          <button type="button" className="boton-enlace" onClick={() => alRevisar(alertas)}>
            Marcar todas como revisadas
          </button>
        )}
      </div>
      <ul>
        {alertas.map((alerta) => (
          <li key={alerta.usuario_id} className={alerta.porcentaje >= 100 ? 'consumo-alerta-excedida' : undefined}>
            <span>
              {alerta.empresa} consumió el {formatearPorcentaje(alerta.porcentaje)}% de su límite mensual (
              {formatearTokens(alerta.tokens)} de {formatearTokens(alerta.limite)} tokens)
            </span>
            <button type="button" className="boton-enlace" onClick={() => alRevisar([alerta])}
              aria-label={`Marcar como revisada la alerta de ${alerta.empresa}`}>
              ✓ Revisada
            </button>
          </li>
        ))}
      </ul>
    </div>
  )
}

// Gráfico de barras de tokens por empresa, de la que más gastó a la que menos.
// Es solo dibujo (la tabla de abajo tiene los mismos datos), por eso los textos van en atributos y no se repiten.
function GraficoEmpresas({ empresas }) {
  const ordenadas = [...empresas].sort((a, b) => b.tokens - a.tokens)
  const mayor = Math.max(1, ...ordenadas.map((fila) => fila.tokens))
  return (
    <div className="consumo-grafico" aria-hidden="true">
      {ordenadas.map((fila) => (
        <div
          key={fila.usuario_id}
          className={fila.alerta ? 'consumo-barra consumo-barra-alerta' : 'consumo-barra'}
          data-empresa={fila.empresa}
          data-tokens={formatearTokens(fila.tokens)}
        >
          <span className="consumo-barra-relleno" style={{ width: `${Math.max(Math.round((fila.tokens / mayor) * 100), 2)}%` }} />
        </div>
      ))}
    </div>
  )
}

// HU-19: alertas de cupo sin leer (una empresa llegó al aviso o agotó sus tokens). También llegan por correo.
function AlertasCupo({ alertas, alLeer }) {
  return (
    <section className="tarjeta consumo-alertas-admin" aria-label="Alertas de tokens">
      <h2>
        🔔 Alertas <span className="consumo-alertas-contador">{alertas.length}</span>
      </h2>
      <ul>
        {alertas.map((alerta) => (
          <li key={alerta.id} className={alerta.tipo === 'CUPO_AGOTADO' ? 'alerta-agotado' : 'alerta-aviso'}>
            <span>{alerta.mensaje}</span>
            <small>{formatearFecha(alerta.fecha)}</small>
            <button type="button" className="boton-enlace" onClick={() => alLeer(alerta.id)}>
              Marcar como leída
            </button>
          </li>
        ))}
      </ul>
    </section>
  )
}

// Tokens reales en los planes: cuánto gasta de verdad un anuncio frente a los tokens con que se fijaron los planes.
function TokensPorAnuncio({ datos }) {
  const medido = datos.anuncios_medidos > 0
  const sube = medido && datos.promedio_real > datos.usado_en_planes
  return (
    <section className="tarjeta consumo-imagenes" aria-label="Tokens por anuncio">
      <h2>Tokens por anuncio</h2>
      <div className="consumo-imagenes-cifras">
        <div>
          <strong>{medido ? datos.promedio_real.toLocaleString('es-PE') : '—'}</strong>
          <span>real (últimos {datos.dias} días, {datos.anuncios_medidos} anuncios)</span>
        </div>
        <div>
          <strong className="consumo-imagenes-limite">{datos.usado_en_planes.toLocaleString('es-PE')}</strong>
          <span>usado para fijar los planes</span>
        </div>
      </div>
      <p className={sube ? 'consumo-aviso-tokens consumo-aviso-tokens-alto' : 'consumo-aviso-tokens'}>
        {!medido
          ? 'Aún no hay anuncios reales este mes para medir.'
          : sube
            ? 'Los anuncios gastan más de lo previsto: conviene revisar los límites de los planes o el modelo de IA.'
            : 'Los planes cubren el gasto real de los anuncios.'}
      </p>
      {datos.por_modelo.length > 0 && (
        <ul className="consumo-modelos">
          {datos.por_modelo.map((fila) => (
            <li key={fila.modelo}>
              {fila.modelo}: {fila.promedio.toLocaleString('es-PE')} tokens por anuncio ({fila.anuncios})
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}

// Control de gasto de las IA de imágenes en el mes: borradores (gratis) y retoques (de pago) por empresa.
function ImagenesDelMes({ imagenes }) {
  return (
    <section className="tarjeta consumo-imagenes" aria-label="Imágenes con IA">
      <h2>Imágenes con IA</h2>
      <div className="consumo-imagenes-cifras">
        <div>
          <strong>{imagenes.borradores}</strong>
          <span>borradores (gratis)</span>
        </div>
        <div>
          <strong className="consumo-imagenes-pago">{imagenes.retoques}</strong>
          <span>retoques (de pago)</span>
        </div>
        <div>
          <strong className="consumo-imagenes-limite">{imagenes.limite_retoques}</strong>
          <span>retoques por empresa al mes</span>
        </div>
        <div>
          <strong className="consumo-imagenes-pago">{imagenes.videos ?? 0}</strong>
          <span>videos con IA (US${(imagenes.costo_videos ?? 0).toFixed(2)})</span>
        </div>
      </div>

      {imagenes.empresas.length === 0 ? (
        <SinResultados>Ninguna empresa ha generado imágenes con IA este mes.</SinResultados>
      ) : (
        <table className="tabla-consumo">
          <thead>
            <tr>
              <th>Empresa</th>
              <th className="consumo-numero">Borradores</th>
              <th className="consumo-numero">Retoques</th>
              <th className="consumo-numero">Videos IA</th>
              <th>Estado</th>
            </tr>
          </thead>
          <tbody>
            {imagenes.empresas.map((fila) => (
              <tr key={fila.usuario_id} className={fila.en_limite ? 'consumo-fila-alerta' : undefined}>
                <td className="consumo-empresa">{fila.empresa}</td>
                <td className="consumo-numero">{fila.borradores}</td>
                <td className="consumo-numero">
                  {fila.retoques} / {imagenes.limite_retoques}
                </td>
                <td className="consumo-numero">
                  {fila.videos ?? 0}
                  {fila.costo_videos > 0 && ` · US$${fila.costo_videos.toFixed(2)}`}
                </td>
                <td>
                  <span className={fila.en_limite ? 'consumo-estado consumo-estado-limite' : 'consumo-estado'}>
                    {fila.en_limite ? 'Llegó al límite' : 'Dentro del límite'}
                  </span>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  )
}

export default function ConsumoTokensView() {
  const { consumo, cargando, error, actualizando, actualizar, leerAlerta, alertasVisibles, marcarRevisada } = useConsumoTokens()

  return (
    <main className="pagina pagina-consumo">
      <header className="pagina-cabecera consumo-cabecera">
        <div>
          <h1>Consumo de IA</h1>
          <p>Tokens que gastó cada empresa en el mes. Se actualiza solo cada 30 segundos.</p>
        </div>
        <button aria-busy={actualizando} type="button" className="boton-secundario" onClick={actualizar} disabled={actualizando}>
          {actualizando ? 'Actualizando' : 'Actualizar'}
        </button>
      </header>

      {error && <div className="aviso aviso-error">{error}</div>}

      {cargando && <Cargando texto="Cargando consumo..." />}

      {consumo && (
        <>
          {consumo.alertas_admin?.length > 0 && <AlertasCupo alertas={consumo.alertas_admin} alLeer={leerAlerta} />}
          <section className="tarjeta consumo-total">
            <span className="consumo-total-etiqueta">Total de {formatearMes(consumo.mes)}</span>
            <strong className="consumo-total-valor">{formatearTokens(consumo.total)}</strong>
            <span className="consumo-total-etiqueta">tokens</span>
          </section>

          <AlertasConsumo alertas={alertasVisibles} alRevisar={marcarRevisada} />

          <section className="tarjeta">
            <h2>Por empresa</h2>

            {consumo.empresas.length === 0 ? (
              <SinResultados>Ninguna empresa ha usado la IA este mes.</SinResultados>
            ) : (
              <>
                <GraficoEmpresas empresas={consumo.empresas} />
                <table className="tabla-consumo">
                  <thead>
                    <tr>
                      <th>Empresa</th>
                      <th className="consumo-numero">Tokens</th>
                      <th className="consumo-numero">% del límite</th>
                      <th className="consumo-numero">Generaciones</th>
                      <th>Última generación</th>
                    </tr>
                  </thead>
                  <tbody>
                    {consumo.empresas.map((fila) => (
                      <tr key={fila.usuario_id} className={fila.alerta ? 'consumo-fila-alerta' : undefined}>
                        <td className="consumo-empresa">{fila.empresa}</td>
                        <td className="consumo-numero">{formatearTokens(fila.tokens)}</td>
                        <td className="consumo-numero">
                          {fila.porcentaje == null ? '—' : `${formatearPorcentaje(fila.porcentaje)}%`}
                        </td>
                        <td className="consumo-numero">{fila.generaciones}</td>
                        <td className="consumo-fecha">{formatearFecha(fila.ultima_generacion)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </>
            )}
          </section>

          {consumo.tokens_por_anuncio && <TokensPorAnuncio datos={consumo.tokens_por_anuncio} />}
          {consumo.imagenes && <ImagenesDelMes imagenes={consumo.imagenes} />}
        </>
      )}
    </main>
  )
}
