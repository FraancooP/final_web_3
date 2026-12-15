<script setup>
import { computed, onMounted, ref } from 'vue'
import { Cylinder } from 'lucide-vue-next'
import { listarCisternas } from '@/services/cisternaService'

const cisternas = ref([])
const busqueda = ref('')
const cargando = ref(true)
const error = ref('')
const litros = new Intl.NumberFormat('es-AR')

const visibles = computed(() => {
  const texto = busqueda.value.trim().toLowerCase()

  return cisternas.value.filter(cisterna =>
    [cisterna.codigoExterno, cisterna.nombre, cisterna.patente].some(valor =>
      String(valor ?? '').toLowerCase().includes(texto)
    )
  )
})

async function cargar() {
  cargando.value = true
  error.value = ''

  try {
    cisternas.value = await listarCisternas()
  } catch {
    error.value = 'No se pudo consultar la lista de cisternas.'
  } finally {
    cargando.value = false
  }
}

onMounted(cargar)
</script>

<template>
  <section class="flota">
    <header class="flota-encabezado">
      <div class="flota-titulo">
        <span class="flota-logo">
          <Cylinder :size="26" aria-hidden="true" />
        </span>
        <h2>Cisternas</h2>
      </div>
    </header>

    <dl class="flota-resumen" aria-label="Resumen de cisternas">
      <div class="flota-tarjeta">
        <dt>Total de cisternas</dt>
        <dd>{{ cargando || error ? '—' : cisternas.length }}</dd>
      </div>

      <div class="flota-tarjeta">
        <dt>Resultados de búsqueda</dt>
        <dd>{{ cargando || error ? '—' : visibles.length }}</dd>
      </div>
    </dl>

    <div class="flota-panel">
      <label>
        Buscar cisterna
        <input v-model="busqueda" type="search" placeholder="Código, nombre o patente">
      </label>

      <div v-if="error" role="alert" class="flota-acciones">
        <span>{{ error }}</span>
        <button type="button" @click="cargar">Reintentar</button>
      </div>

      <p v-else-if="cargando" role="status">Consultando cisternas…</p>

      <p v-else-if="!cisternas.length">
        Todavía no hay cisternas registradas.
        <RouterLink :to="{ name: 'Camiones' }">Ir al alta de camiones</RouterLink>
      </p>

      <p v-else-if="!visibles.length">No hay cisternas que coincidan con la búsqueda.</p>

      <div v-else class="flota-tabla">
        <table>
          <thead>
            <tr>
              <th scope="col">Código externo</th>
              <th scope="col">Nombre</th>
              <th scope="col" class="numero">Capacidad (L)</th>
              <th scope="col">Patente</th>
            </tr>
          </thead>

          <tbody>
            <tr v-for="cisterna in visibles" :key="cisterna.id">
              <th scope="row">
                <span class="flota-identidad">
                  <Cylinder :size="17" aria-hidden="true" />
                  {{ cisterna.codigoExterno }}
                </span>
              </th>
              <td>{{ cisterna.nombre || '—' }}</td>
              <td class="numero">
                {{ cisterna.capacidad == null ? '—' : litros.format(cisterna.capacidad) }}
              </td>
              <td>{{ cisterna.patente || 'Sin asignar' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </section>
</template>

<style scoped src="../assets/flota.css"></style>