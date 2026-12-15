import api from './api'

const url = '/productos'

export default {

  // Listar productos

  getProductos: signal =>
    api.get(url, {
      signal,
      timeout: 10000
    }),

  // Obtener producto individual

  obtener: id =>
    api.get(`${url}/${id}`),

  // Crear producto

  crear: datos =>
    api.post(url, datos),

  // Modificar producto

  editar: (id, datos) =>
    api.put(`${url}/${id}`, datos),

  // Modificar temperatura

  umbral: (id, valor) =>
    api.patch(
      `${url}/${id}/umbral`,
      {
        umbralTemperatura: valor
      }
    ),

  // Eliminar producto

  eliminar: id =>
    api.delete(`${url}/${id}`)

}