import api from './api'

class AuthService {

  // ========================================
  // INICIAR SESIÓN
  // ========================================

  async login(username, password) {

    const { data } = await api.post(

      '/auth/login',

      {
        username,
        password
      }

    )

    // Solo cuentas internas en el dashboard

    if (
      !data.token ||
      !['ADMIN', 'OPERADOR'].includes(data.rol)
    ) {

      this.logout()

      throw new Error(
        'Acceso exclusivo para cuentas internas'
      )

    }

    // Guardar JWT

    localStorage.setItem(
      'token',
      data.token
    )

    // Guardar datos del usuario autenticado

    localStorage.setItem(

      'user',

      JSON.stringify({

        userId: data.userId,

        username: data.username,

        email: data.email,

        rol: data.rol

      })

    )

    return data

  }

  // ========================================
  // CERRAR SESIÓN
  // ========================================

  logout() {

    localStorage.removeItem('token')

    localStorage.removeItem('user')

  }

  // ========================================
  // RECUPERAR USUARIO
  // ========================================

  getCurrentUser() {

    return JSON.parse(
      localStorage.getItem('user') || 'null'
    )

  }

  // ========================================
  // RECUPERAR TOKEN
  // ========================================

  getToken() {

    return localStorage.getItem('token')

  }

  // ========================================
  // COMPROBAR AUTENTICACIÓN
  // ========================================

  isAuthenticated() {

    return !!this.getToken()

      && ['ADMIN', 'OPERADOR'].includes(
        this.getCurrentUser()?.rol
      )

  }

}

export default new AuthService()