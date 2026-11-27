// Candado de las funciones que dependen del plan (reemplaza al emoji 🔒).
// - cerrado: tu plan no la incluye (el botón lleva a Planes).
// - abierto: tu plan sí la incluye. Al aparecer se abre con una animación corta (se apaga con "reducir movimiento").
// Estilos en sistema-diseno.css (.icono-candado).
export default function IconoCandado({ abierto = false, tamano = 16 }) {
  return (
    <svg
      className={abierto ? 'icono-candado icono-candado-abierto' : 'icono-candado'}
      width={tamano}
      height={tamano}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      {/* Arco: en el abierto queda levantado hacia la izquierda. */}
      <path className="candado-arco" d="M8 11V7.5a4 4 0 0 1 8 0V11" />
      <rect x="5" y="11" width="14" height="10" rx="2.5" />
      <circle cx="12" cy="16" r="1.3" fill="currentColor" stroke="none" />
    </svg>
  )
}

// Etiqueta verde "Incluido en tu plan …" con el candado abierto.
export function IncluidoEnPlan({ plan }) {
  return (
    <span className="etiqueta-incluido">
      <IconoCandado abierto />
      Incluido en tu plan{plan ? ` ${plan}` : ''}
    </span>
  )
}
