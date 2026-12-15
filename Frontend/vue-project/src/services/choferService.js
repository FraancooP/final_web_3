import api from './api'

export async function listarChoferes() {
  const { data } = await api.get('/choferes')
  return data
}

export async function crearChofer(chofer) {
  const { data } = await api.post('/choferes', chofer)
  return data
}