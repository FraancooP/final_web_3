import api from './api'

export async function listarAlarmasPendientes(config) {
  const { data } = await api.get('/alarmas/pendientes', config)
  return data
}

export async function aceptarAlarma(id, observacion = '') {
  await api.post(`/alarmas/${id}/aceptacion`, {
    observacion: observacion.trim() || null
  })
}