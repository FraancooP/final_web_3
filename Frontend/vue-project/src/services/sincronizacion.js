// Agrupa cambios solapados. Una petición iniciada antes de un cambio nunca
// sustituye la lectura solicitada para ese cambio.
export function crearSincronizacion(leer, alFallar) {
  const control = new AbortController()
  let ocupada = false
  let repetir = false
  let reintento

  async function actualizar() {
    if (control.signal.aborted) return
    if (ocupada) {
      repetir = true
      return
    }
    ocupada = true
    clearTimeout(reintento)
    try {
      await leer(control.signal)
    } catch (error) {
      if (!control.signal.aborted) {
        alFallar(error)
        reintento = setTimeout(actualizar, 5000)
      }
    } finally {
      ocupada = false
      if (repetir && !control.signal.aborted) {
        repetir = false
        void actualizar()
      }
    }
  }

  function cancelar() {
    control.abort()
    clearTimeout(reintento)
  }
  return { actualizar, cancelar }
}
