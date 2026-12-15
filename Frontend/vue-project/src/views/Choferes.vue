<script setup>
import { computed, onMounted, ref } from 'vue'
import { toast } from 'vue-sonner'
import { crearChofer, listarChoferes } from '@/services/choferService'

const choferes = ref([])
const busqueda = ref('')
const cargando = ref(false)
const guardando = ref(false)
const mostrarAlta = ref(false)
const errorListado = ref('')
const errorAlta = ref('')

function formularioVacio() {
  return {
    nombre: '',
    apellido: '',
    documento: '',
    codigoExterno: ''
  }
}

const formulario = ref(formularioVacio())

const choferesFiltrados = computed(() => {
  const texto = busqueda.value.trim().toLocaleLowerCase('es-AR')

  if (!texto) return choferes.value

  return choferes.value.filter((chofer) => {
    const datos = [
      chofer.apellido,
      chofer.nombre,
      chofer.documento,
      chofer.codigoExterno
    ]

    return datos.join(' ').toLocaleLowerCase('es-AR').includes(texto)
  })
})

async function cargarChoferes() {
  if (cargando.value) return

  cargando.value = true
  errorListado.value = ''

  try {
    choferes.value = await listarChoferes()
  } catch {
    errorListado.value = 'No se pudo actualizar la lista de choferes.'
  } finally {
    cargando.value = false
  }
}

function abrirAlta() {
  formulario.value = formularioVacio()
  errorAlta.value = ''
  mostrarAlta.value = true
}

function cancelarAlta() {
  mostrarAlta.value = false
  errorAlta.value = ''
}

async function guardarChofer() {
  if (guardando.value) return

  guardando.value = true
  errorAlta.value = ''

  try {
    const creado = await crearChofer(formulario.value)

    mostrarAlta.value = false
    busqueda.value = ''
    toast.success(`Chofer creado · ID ${creado.id}`)

    await cargarChoferes()
  } catch (error) {
    const respuesta = error.response?.data

    if (typeof respuesta?.mensaje === 'string') {
      errorAlta.value = respuesta.mensaje
    } else if (error.response?.status === 409) {
      errorAlta.value = 'Ya existe un chofer con ese documento o código externo.'
    } else if (error.response?.status === 400) {
      errorAlta.value = 'Revisá los datos ingresados e intentá nuevamente.'
    } else {
      errorAlta.value = 'No se pudo confirmar el alta. Actualizá la lista antes de reintentar.'
    }
  } finally {
    guardando.value = false
  }
}

onMounted(cargarChoferes)
</script>

<template>
  <div class="p-6">
    <!-- Encabezado -->
    <div class="mb-6 flex flex-wrap items-center justify-between gap-3">
      <h2 class="text-2xl font-bold text-gray-900">Choferes</h2>

      <button
        v-if="!mostrarAlta"
        type="button"
        class="rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
        :disabled="cargando || guardando"
        @click="abrirAlta"
      >
        + Crear chofer
      </button>
    </div>

    <!-- Formulario de alta -->
    <form
      v-if="mostrarAlta"
      class="mb-5 rounded-lg bg-white p-5 shadow"
      @submit.prevent="guardarChofer"
    >
      <h3 class="mb-4 text-lg font-semibold text-gray-900">Nuevo chofer</h3>

      <fieldset
        class="grid grid-cols-1 gap-4 md:grid-cols-2"
        :disabled="guardando"
      >
        <label class="text-sm font-medium text-gray-700">
          Nombre
          <input
            v-model.trim="formulario.nombre"
            type="text"
            required
            maxlength="255"
            class="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 focus:ring-2 focus:ring-blue-500"
          >
        </label>

        <label class="text-sm font-medium text-gray-700">
          Apellido
          <input
            v-model.trim="formulario.apellido"
            type="text"
            required
            maxlength="255"
            class="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 focus:ring-2 focus:ring-blue-500"
          >
        </label>

        <label class="text-sm font-medium text-gray-700">
          Documento
          <input
            v-model.trim="formulario.documento"
            type="text"
            required
            maxlength="255"
            class="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 focus:ring-2 focus:ring-blue-500"
          >
        </label>

        <label class="text-sm font-medium text-gray-700">
          Código externo
          <input
            v-model.trim="formulario.codigoExterno"
            type="text"
            required
            maxlength="50"
            class="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2 focus:ring-2 focus:ring-blue-500"
          >
        </label>
      </fieldset>

      <p v-if="errorAlta" role="alert" class="mt-3 text-sm text-red-700">
        {{ errorAlta }}
      </p>

      <div class="mt-4 flex flex-wrap gap-2">
        <button
          type="submit"
          :disabled="guardando"
          class="rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
        >
          {{ guardando ? 'Guardando…' : 'Guardar chofer' }}
        </button>

        <button
          type="button"
          :disabled="guardando"
          class="rounded-lg border border-gray-300 px-4 py-2 text-sm text-gray-700 hover:bg-gray-50"
          @click="cancelarAlta"
        >
          Cancelar
        </button>
      </div>
    </form>

    <!-- Búsqueda -->
    <div class="mb-4">
      <input
        v-model="busqueda"
        type="search"
        aria-label="Buscar chofer"
        placeholder="Buscar por apellido, nombre, documento o código..."
        class="w-full rounded-lg border border-gray-300 px-4 py-2 text-sm focus:border-transparent focus:ring-2 focus:ring-blue-500"
      >
    </div>

    <!-- Tabla -->
    <div class="overflow-hidden rounded-lg bg-white shadow">
      <div class="overflow-x-auto">
        <table class="min-w-full divide-y divide-gray-200">
          <thead class="bg-gray-50">
            <tr>
              <th
                scope="col"
                class="px-4 py-3 text-left text-xs font-medium uppercase tracking-wider text-gray-500"
              >
                Apellido y nombre
              </th>
              <th
                scope="col"
                class="px-4 py-3 text-left text-xs font-medium uppercase tracking-wider text-gray-500"
              >
                Documento
              </th>
              <th
                scope="col"
                class="px-4 py-3 text-left text-xs font-medium uppercase tracking-wider text-gray-500"
              >
                Código externo
              </th>
            </tr>
          </thead>

          <tbody class="divide-y divide-gray-200">
            <tr
              v-for="chofer in choferesFiltrados"
              :key="chofer.id"
              class="transition-colors hover:bg-gray-50"
            >
              <td class="px-4 py-3">
                <div class="flex items-center gap-2">
                  <svg
                    aria-hidden="true"
                    class="h-4 w-4 shrink-0 text-gray-500"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="2"
                  >
                    <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" />
                    <circle cx="12" cy="7" r="4" />
                  </svg>

                  <span class="text-sm font-semibold text-gray-900">
                    {{ chofer.apellido }} {{ chofer.nombre }}
                  </span>
                </div>
              </td>

              <td class="px-4 py-3 font-mono text-sm text-gray-700">
                {{ chofer.documento }}
              </td>

              <td class="px-4 py-3 font-mono text-sm text-gray-700">
                {{ chofer.codigoExterno }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="errorListado" role="alert" class="py-8 text-center">
        <p class="text-sm text-red-700">{{ errorListado }}</p>
        <button
          type="button"
          class="mt-2 text-sm font-semibold text-blue-600"
          @click="cargarChoferes"
        >
          Volver a cargar
        </button>
      </div>

      <p v-else-if="cargando" role="status" class="py-8 text-center text-gray-600">
        Consultando choferes…
      </p>

      <p v-else-if="!choferes.length" class="py-8 text-center text-gray-600">
        Todavía no hay choferes registrados.
      </p>

      <p v-else-if="!choferesFiltrados.length" class="py-8 text-center text-gray-600">
        No hay coincidencias para esa búsqueda.
      </p>
    </div>

    <!-- Resumen -->
    <div v-if="!cargando && !errorListado" class="mt-6 grid grid-cols-2 gap-4">
      <div class="rounded-lg bg-white p-4 shadow">
        <div class="text-sm text-gray-600">Total de choferes</div>
        <div class="text-2xl font-bold text-gray-900">{{ choferes.length }}</div>
      </div>

      <div class="rounded-lg bg-white p-4 shadow">
        <div class="text-sm text-gray-600">Resultados de búsqueda</div>
        <div class="text-2xl font-bold text-blue-600">{{ choferesFiltrados.length }}</div>
      </div>
    </div>
  </div>
</template>