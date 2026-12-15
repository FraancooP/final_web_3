import api from './api'

export async function listarCamiones() {
  const { data } = await api.get('/camiones')
  return data
}

export async function crearCamion(camion) {
  const { data } = await api.post('/camiones', camion)
  return data
}