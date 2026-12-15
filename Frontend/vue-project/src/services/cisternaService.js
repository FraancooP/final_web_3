import api from './api'

export async function listarCisternas() {
  const { data } = await api.get('/cisternas')
  return data
}