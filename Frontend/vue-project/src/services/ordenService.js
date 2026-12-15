import api from './api'

// ========================================
// SERVICIO DE ÓRDENES
// ========================================

const ordenService = {

  // Obtener todas las órdenes

  getOrdenes(config) {
    return api.get('/ordenes', config)
  },

  // Obtener una orden individual

  getOrdenById(id, config) {
    return api.get(
      `/ordenes/${id}`,
      config
    )
  },

  // Obtener historial de mediciones

  getHistorial(id, config) {
    return api.get(
      `/ordenes/${id}/historial`,
      config
    )
  },

  // Obtener conciliación

  getConciliacion(id) {
    return api.get(
      `/ordenes/${id}/conciliacion`
    )
  },

  // Crear una orden externa

  crearOrden(datos) {
    return api.post(
      '/integration/cli1/ordenes/externa',
      datos
    )
  }

}

export default ordenService