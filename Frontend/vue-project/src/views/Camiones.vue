<script setup>
import { computed, onMounted, ref } from 'vue'
import { Plus, Truck } from 'lucide-vue-next'
import { toast } from 'vue-sonner'
import { crearCamion, listarCamiones } from '@/services/camionService'

const camiones = ref([])
const busqueda = ref('')
const cargando = ref(true)
const errorLista = ref('')
const errorAlta = ref('')
const guardando = ref(false)
const formulario = ref(null)

let siguienteClave = 0

function nuevaCisterna() {
  return {
    clave: ++siguienteClave,
    codigoExterno: '',
    nombre: '',
    capacidad: ''
  }
}

function abrirFormulario() {
  errorAlta.value = ''
  formulario.value = {
    patente: '',
    codigoExterno: '',
    descripcion: '',
    cisternas: [nuevaCisterna()]
  }
}

const visibles = computed(() => {
  const texto = busqueda.value.trim().toLowerCase()

  return camiones.value.filter(camion =>
    [camion.patente, camion.codigoExterno, camion.descripcion].some(valor =>
      String(valor ?? '').toLowerCase().includes(texto)
    )
  )
})

async function cargar() {
  cargando.value = true
  errorLista.value = ''

  try {
    camiones.value = await listarCamiones()
  } catch {
    errorLista.value = 'No se pudo consultar la lista de camiones.'
  } finally {
    cargando.value = false
  }
}

async function guardar() {
  if (guardando.value) return

  const f = formulario.value
  const codigos = new Set()
  const cisternas = []

  errorAlta.value = ''

  for (const fila of f.cisternas) {
    const codigo = fila.codigoExterno.trim()
    const capacidad = Number(fila.capacidad)

    if (!codigo || !Number.isInteger(capacidad) || capacidad < 1 || capacidad > 2147483647) {
      errorAlta.value = 'Cada cisterna necesita un código y una capacidad positiva en litros enteros.'
      return
    }

    if (codigos.has(codigo.toUpperCase())) {
      errorAlta.value = `El código de cisterna «${codigo}» aparece dos veces.`
      return
    }

    codigos.add(codigo.toUpperCase())
    cisternas.push({
      codigoExterno: codigo,
      nombre: fila.nombre.trim(),
      capacidad
    })
  }

  guardando.value = true

  try {
    const creado = await crearCamion({
      patente: f.patente.trim().toUpperCase(),
      codigoExterno: f.codigoExterno.trim(),
      descripcion: f.descripcion.trim(),
      cisternas
    })

    formulario.value = null
    busqueda.value = ''
    toast.success(`Camión ${creado.patente} creado`)
    await cargar()
  } catch (error) {
    errorAlta.value = error.response?.data?.mensaje || (
      error.response?.status === 409
        ? 'La patente o un código externo ya está registrado.'
        : 'No se pudo confirmar el alta. Consultá el listado antes de reintentar.'
    )
  } finally {
    guardando.value = false
  }
}

onMounted(cargar)
</script>

<template>
  <section class="flota">
    <header class="flota-encabezado">
      <div class="flota-titulo">
        <span class="flota-logo">
          <Truck :size="26" aria-hidden="true" />
        </span>
        <h2>Camiones</h2>
      </div>

      <button
        v-if="!formulario"
        class="accion-principal"
        type="button"
        :disabled="guardando || cargando"
        @click="abrirFormulario"
      >
        <Plus :size="16" aria-hidden="true" />
        Crear camión
      </button>
    </header>

    <dl class="flota-resumen" aria-label="Resumen de camiones">
      <div class="flota-tarjeta">
        <dt>Total de camiones</dt>
        <dd>{{ cargando || errorLista ? '—' : camiones.length }}</dd>
      </div>

      <div class="flota-tarjeta">
        <dt>Resultados de búsqueda</dt>
        <dd>{{ cargando || errorLista ? '—' : visibles.length }}</dd>
      </div>
    </dl>

    <form v-if="formulario" class="flota-panel" @submit.prevent="guardar">
      <h3>Nuevo camión</h3>

      <fieldset :disabled="guardando">
        <div class="flota-campos">
          <label>
            Patente
            <input v-model.trim="formulario.patente" required maxlength="10">
          </label>

          <label>
            Código externo del camión
            <input v-model.trim="formulario.codigoExterno" required maxlength="50">
          </label>
        </div>

        <label>
          Descripción (opcional)
          <input v-model.trim="formulario.descripcion">
        </label>

        <div
          v-for="(cisterna, indice) in formulario.cisternas"
          :key="cisterna.clave"
          class="flota-cisterna"
        >
          <div class="flota-encabezado">
            <h4>Cisterna {{ indice + 1 }}</h4>

            <button
              v-if="formulario.cisternas.length > 1"
              type="button"
              :aria-label="`Quitar cisterna ${indice + 1}`"
              @click="formulario.cisternas.splice(indice, 1)"
            >
              Quitar
            </button>
          </div>

          <div class="flota-campos">
            <label>
              Código de cisterna
              <input v-model.trim="cisterna.codigoExterno" required maxlength="50">
            </label>

            <label>
              Nombre (opcional)
              <input v-model.trim="cisterna.nombre" maxlength="255">
            </label>

            <label>
              Capacidad (L)
              <input
                v-model.number="cisterna.capacidad"
                type="number"
                min="1"
                max="2147483647"
                step="1"
                required
              >
            </label>
          </div>
        </div>

        <div>
          <button type="button" @click="formulario.cisternas.push(nuevaCisterna())">
            <Plus :size="15" aria-hidden="true" />
            Agregar cisterna
          </button>
        </div>
      </fieldset>

      <p v-if="errorAlta" class="flota-error" role="alert">{{ errorAlta }}</p>

      <div class="flota-acciones">
        <button class="accion-principal" :disabled="guardando" type="submit">
          {{ guardando ? 'Guardando…' : 'Guardar camión' }}
        </button>

        <button :disabled="guardando" type="button" @click="formulario = null">
          Cancelar
        </button>
      </div>
    </form>

    <div class="flota-panel">
      <label>
        Buscar camión
        <input v-model="busqueda" type="search" placeholder="Patente, código o descripción">
      </label>

      <div v-if="errorLista" role="alert" class="flota-acciones">
        <span>{{ errorLista }}</span>
        <button type="button" @click="cargar">Reintentar</button>
      </div>

      <p v-else-if="cargando" role="status">Consultando camiones…</p>
      <p v-else-if="!camiones.length">Todavía no hay camiones registrados.</p>
      <p v-else-if="!visibles.length">No hay camiones que coincidan con la búsqueda.</p>

      <div v-else class="flota-tabla">
        <table>
          <thead>
            <tr>
              <th scope="col">Patente</th>
              <th scope="col">Código externo</th>
              <th scope="col">Descripción</th>
            </tr>
          </thead>

          <tbody>
            <tr v-for="camion in visibles" :key="camion.id">
              <th scope="row">
                <span class="flota-identidad">
                  <Truck :size="17" aria-hidden="true" />
                  {{ camion.patente }}
                </span>
              </th>
              <td>{{ camion.codigoExterno }}</td>
              <td>{{ camion.descripcion || '—' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </section>
</template>

<style scoped src="../assets/flota.css"></style>