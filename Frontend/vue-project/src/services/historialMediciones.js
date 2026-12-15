// REST devuelve "id"; CLI3 envía "detalleId". Un mismo detalle puede llegar
// por ambas vías mientras se carga el historial o se recupera la conexión.
export function normalizarMedicion(m) {
  return { ...m, id: m.id ?? m.detalleId }
}

function firma(m) {
  // El endpoint devuelve float; WebSocket puede enviar ese float ensanchado a double.
  const valores = [m.masaAcumulada, m.temperatura, m.densidad, m.caudal].map(Math.fround)
  return [m.estampaTiempo, ...valores].join('|')
}

export function unirHistorial(historial, recibidas) {
  const filas = historial.map(normalizarMedicion)
  const ids = new Set(filas.filter(m => m.id != null).map(m => String(m.id)))
  // También admite DTO históricos sin id, respetando el número de muestras.
  const sinId = new Map()
  for (let i = 0; i < filas.length; i++) {
    if (filas[i].id != null) continue
    const clave = firma(filas[i])
    if (!sinId.has(clave)) sinId.set(clave, [])
    sinId.get(clave).push(i)
  }
  for (const dato of recibidas) {
    const m = normalizarMedicion(dato)
    const id = String(m.id)
    if (ids.has(id)) continue
    ids.add(id)
    const coincidencias = sinId.get(firma(m))
    if (coincidencias?.length) filas[coincidencias.shift()] = m
    else filas.push(m)
  }
  return filas.sort((a, b) => a.estampaTiempo - b.estampaTiempo || (a.id ?? 0) - (b.id ?? 0))
}

export function aplicarMedicion(orden, m) {
  if (!orden || String(orden.id) !== String(m.ordenId)) return
  if (orden.estado !== 'CON_PESAJE_INICIAL') return
  if (Date.parse(orden.ultimaActualizacion) > m.estampaTiempo) return
  if (orden.ultimaMasaAcomulada != null && m.masaAcumulada < orden.ultimaMasaAcomulada) return
  const fecha = new Date(m.estampaTiempo).toISOString()
  orden.fechaInicioCarga ??= fecha
  orden.ultimaActualizacion = fecha
  orden.ultimaMasaAcomulada = m.masaAcumulada
  orden.ultimaTemperatura = m.temperatura
  orden.ultimaDensidad = m.densidad
  orden.ultimoCaudal = m.caudal
}
