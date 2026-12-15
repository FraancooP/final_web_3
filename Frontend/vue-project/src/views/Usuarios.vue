<script setup>
import {
  ref,
  onMounted
} from 'vue'

import { Users } from 'lucide-vue-next'

import { toast } from 'vue-sonner'

import api from '@/services/api'

import auth from '@/services/authService'

// ========================================
// USUARIO ACTUAL
// ========================================

const actual = auth.getCurrentUser()

// ========================================
// GRUPOS DE USUARIOS
// ========================================

const grupos = [

  {
    titulo: 'Internos',
    roles: ['ADMIN', 'OPERADOR']
  },

  {
    titulo: 'Externos',
    roles: ['CLI1', 'CLI2', 'CLI3']
  }

]

// ========================================
// VARIABLES REACTIVAS
// ========================================

const cuentas = ref([])

const formulario = ref(null)

const ocupado = ref(false)

const error = ref('')

// ========================================
// LISTAR USUARIOS
// ========================================

async function cargar() {

  ocupado.value = true

  error.value = ''

  try {

    const respuesta = await api.get(
      '/usuarios'
    )

    cuentas.value = respuesta.data

  } catch {

    error.value =
      'No se pudo actualizar la lista de usuarios.'

  } finally {

    ocupado.value = false

  }

}

// ========================================
// ABRIR FORMULARIO
// ========================================

function abrir(cuenta) {

  error.value = ''

  formulario.value = cuenta

    ? { ...cuenta }

    : {
        username: '',
        email: '',
        password: '',
        rol: 'OPERADOR',
        enabled: true
      }

}

// ========================================
// GUARDAR USUARIO
// ========================================

async function guardar() {

  if (ocupado.value) {
    return
  }

  ocupado.value = true

  error.value = ''

  const f = formulario.value

  try {

    if (f.userId) {

      // MODIFICAR CUENTA

      await api.put(
        '/usuarios/' + f.userId,

        {

          username: f.username,

          email: f.email,

          rol: f.rol,

          enabled: f.enabled,

          version: f.version

        }
      )

    } else {

      // CREAR CUENTA

      await api.post(
        '/usuarios',
        f
      )

    }

  } catch (e) {

    error.value =
      e.response?.data?.mensaje ||
      'No se pudo guardar la cuenta.'

    ocupado.value = false

    return

  }

  formulario.value = null

  toast.success('Cuenta guardada')

  await cargar()

}

// ========================================
// INICIALIZACIÓN
// ========================================

onMounted(cargar)

</script>

<template>

  <section class="flota">

    <!-- ==================================
         ENCABEZADO
    =================================== -->

    <header class="flota-encabezado">

      <div class="flota-titulo">

        <span class="flota-logo">
          <Users />
        </span>

        <h2>Usuarios</h2>

      </div>

      <button
        v-if="!formulario"
        class="accion-principal"
        :disabled="ocupado"
        @click="abrir()"
      >

        Agregar usuario

      </button>

    </header>

    <!-- ==================================
         TARJETAS DE RESUMEN
    =================================== -->

    <dl
      v-if="!formulario"
      class="flota-resumen"
    >

      <div
        v-for="g in grupos"
        :key="g.titulo"
        class="flota-tarjeta"
      >

        <dt>
          {{ g.titulo }}
        </dt>

        <dd>

          {{
            cuentas.filter(
              u => g.roles.includes(u.rol)
            ).length
          }}

        </dd>

      </div>

    </dl>

    <!-- ==================================
         FORMULARIO DE USUARIOS
    =================================== -->

    <form
      v-if="formulario"
      class="flota-panel"
      @submit.prevent="guardar"
    >

      <h3>

        {{
          formulario.userId
            ? 'Editar cuenta'
            : 'Nueva cuenta'
        }}

      </h3>

      <fieldset :disabled="ocupado">

        <div class="flota-campos">

          <!-- USUARIO -->

          <label>

            Usuario

            <input
              v-model.trim="formulario.username"
              required
              maxlength="100"
              placeholder="Nombre de usuario"
            >

          </label>

          <!-- EMAIL -->

          <label>

            Correo

            <input
              v-model.trim="formulario.email"
              type="email"
              required
              maxlength="255"
              placeholder="usuario@ejemplo.com"
            >

          </label>

          <!-- CONTRASEÑA -->

          <label v-if="!formulario.userId">

            Contraseña

            <input
              v-model="formulario.password"
              type="password"
              autocomplete="new-password"
              required
              minlength="8"
              placeholder="Mínimo 8 caracteres"
            >

          </label>

          <!-- ROL -->

          <label>

            Rol

            <select
              v-model="formulario.rol"
              required
            >

              <optgroup
                v-for="g in grupos"
                :key="g.titulo"
                :label="g.titulo"
              >

                <option
                  v-for="rol in g.roles"
                  :key="rol"
                >

                  {{ rol }}

                </option>

              </optgroup>

            </select>

          </label>

        </div>

        <!-- ESTADO -->

        <label class="flota-acciones">

          <input
            type="checkbox"
            v-model="formulario.enabled"
          >

          Habilitada

        </label>

        <!-- BOTONES -->

        <div class="flota-acciones">

          <button
            class="accion-principal"
            type="submit"
          >

            Guardar

          </button>

          <button
            type="button"
            @click="
              formulario = null;
              error = ''
            "
          >

            Cancelar

          </button>

        </div>

      </fieldset>

    </form>

    <!-- ==================================
         MENSAJES DE ERROR
    =================================== -->

    <p
      v-if="error"
      class="flota-error"
      role="alert"
    >

      {{ error }}

      <button
        @click="
          formulario = null;
          cargar()
        "
      >
        Recargar lista
      </button>

    </p>

    <p
      v-if="ocupado"
      role="status"
    >

      Actualizando…

    </p>

    <!-- ==================================
         TABLAS DE USUARIOS
    =================================== -->

    <article
      v-for="g in grupos"
      :key="g.titulo"
      class="flota-panel"
    >

      <h3>{{ g.titulo }}</h3>

      <div class="flota-tabla">

        <table>

          <thead>

            <tr>

              <th>Usuario</th>

              <th>Correo</th>

              <th>Rol</th>

              <th>Estado</th>

              <th>Acción</th>

            </tr>

          </thead>

          <tbody>

            <tr
              v-for="u in cuentas.filter(
                c => g.roles.includes(c.rol)
              )"
              :key="u.userId"
            >

              <th>

                {{ u.username }}

              </th>

              <td>

                {{ u.email }}

              </td>

              <td>

                <span class="rol">

                  {{ u.rol }}

                </span>

              </td>

              <td>

                <span
                  :class="
                    u.enabled
                      ? 'habilitado'
                      : 'deshabilitado'
                  "
                >

                  {{
                    u.enabled
                      ? 'Habilitada'
                      : 'Deshabilitada'
                  }}

                </span>

              </td>

              <td>

                <span
                  v-if="u.userId === actual.userId"
                >

                  Tu cuenta

                </span>

                <button
                  v-else
                  :disabled="ocupado || !!formulario"
                  @click="abrir(u)"
                >

                  Editar

                </button>

              </td>

            </tr>

          </tbody>

        </table>

      </div>

    </article>

  </section>

</template>

<style scoped src="../assets/flota.css"></style>

<style scoped>

select {
  background: var(--campo-flota);
  color: inherit;
  padding: 0.6rem;
  border: 1px solid var(--borde-flota);
  border-radius: 0.45rem;
}

h3 {
  font-weight: 700;
  font-size: 1.15rem;
}

.rol {
  padding: 5px 10px;
  border-radius: 8px;
  background: #0284c720;
  color: var(--marca-flota);
  font-size: 12px;
  font-weight: 700;
}

.habilitado,
.deshabilitado {
  display: inline-flex;
  padding: 5px 10px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 600;
}

.habilitado {
  background: #065f46;
  color: #d1fae5;
}

.deshabilitado {
  background: #991b1b;
  color: #fee2e2;
}

</style>