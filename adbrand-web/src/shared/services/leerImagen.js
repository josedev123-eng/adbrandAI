// Lee una imagen (JPG o PNG) elegida por el usuario como data URL, para mandarla al servidor.
export function leerImagen(archivo) {
  return new Promise((resolver, rechazar) => {
    const lector = new FileReader()
    lector.onload = () => resolver(String(lector.result))
    lector.onerror = () => rechazar(lector.error)
    lector.readAsDataURL(archivo)
  })
}
