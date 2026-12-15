<script setup>
import {
  computed,
  inject,
  onMounted,
  onUnmounted,
  ref,
  watch
} from 'vue'

import {
  ClipboardList,
  ArrowUp,
  ArrowDown,
  Plus
} from 'lucide-vue-next'

import servicio from '@/services/ordenService'

import {
  observarTablero,
  estadoSocket
} from '@/services/medicionesSocket'

import {
  aplicarMedicion
} from '@/services/historialMediciones'

import {
  crearSincronizacion
} from '@/services/sincronizacion'

// ========================================
// VARIABLES REACTIVAS
// ========================================

const ordenes = ref([])

const panel = inject('panelAlarmas', null)

const hora = ref('')

const error = ref(false)

let dejarDeObservar

let duranteConsulta = null

// ========================================
// ÚLTIMA ACTUALIZACIÓN
// ========================================

function marcarLectura() {

  hora.value = new Date()
    .toLocaleTimeString('es-AR')

}

// ========================================
// CARGA INICIAL DE ÓRDENES
// ========================================

const sync = crearSincronizacion(

  async signal => {

    duranteConsulta = new Map()

    try {

      const { data } = await servicio.getOrdenes({
        signal,
        timeout: 10000
      })

      if (signal.aborted) return

      if (!Array.isArray(data)) {
        throw Error('Listado inválido')
      }

      // Incorporar mediciones recibidas
      // mientras se consultaba el backend

      for (const o of data) {

        const m = duranteConsulta.get(
          String(o.id)
        )

        if (m) {
          aplicarMedicion(o, m)
        }

      }

      ordenes.value = data

      error.value = false

      marcarLectura()

    } finally {

      duranteConsulta = null

    }

  },

  () => {
    error.value = true
  }

)

// ========================================
// WEBSOCKET
// ========================================

onMounted(() => {

  dejarDeObservar = observarTablero({

    sincronizar: sync.actualizar,

    cambio(c) {

      if (c.tipo === 'ORDENES') {
        sync.actualizar()
      }

    },

    medicion(m) {

      const id = String(m.ordenId)

      const anterior = duranteConsulta?.get(id)

      if (
        !anterior ||
        m.estampaTiempo >= anterior.estampaTiempo
      ) {
        duranteConsulta?.set(id, m)
      }

      const o = ordenes.value.find(
        f => String(f.id) === id
      )

      if (o) {

        aplicarMedicion(o, m)

        marcarLectura()

      } else if (!duranteConsulta) {

        sync.actualizar()

      }

    }

  })

  sync.actualizar()

})

// ========================================
// DESTRUIR SUSCRIPCIÓN
// ========================================

onUnmounted(() => {

  dejarDeObservar?.()

  sync.cancelar()

})

// ========================================
// ESTADOS Y COLORES
// ========================================

const fases = {

  PENDIENTE_PESAJE_INICIAL: [
    'Sin pesar',
    '#e9a52a'
  ],

  CON_PESAJE_INICIAL: [
    'Con tara',
    '#609aff'
  ],

  EN_CARGA: [
    'En carga',
    '#10ba91'
  ],

  CERRADA_PARA_CARGAR: [
    'Carga cerrada',
    '#b78afa'
  ],

  FINALIZADA: [
    'Finalizada',
    '#32bddc'
  ]

}

const secuencia = Object.keys(fases)

// ========================================
// DETERMINAR ESTADO VISUAL
// ========================================

function fase(o) {

  return o.estado === 'CON_PESAJE_INICIAL'
    && o.fechaInicioCarga

    ? 'EN_CARGA'

    : o.estado

}

// ========================================
// ESTADO DE ALARMAS
// ========================================

function alarma(o) {

  const pendientes =
    panel?.value?.numerosPendientes

  if (
    !pendientes ||
    estadoSocket.value !== 'En vivo'
  ) {

    return 'Sin confirmar'

  }

  return pendientes.has(
    String(o.numeroOrden)
  )

    ? 'Pendiente'

    : 'Sin pendientes'

}

// ========================================
// CÁLCULO DE ETA
// ========================================

function eta(o) {

  if (

    fase(o) !== 'EN_CARGA' ||

    !(o.ultimoCaudal > 0) ||

    !(o.presetKg > 0) ||

    o.ultimaMasaAcomulada == null

  ) {

    return '—'

  }

  const kg = Math.max(
    0,
    o.presetKg - o.ultimaMasaAcomulada
  )

  return Math.ceil(
    kg * 60 / o.ultimoCaudal
  ) + ' min'

}

// ========================================
// FORMATO DE FECHAS
// ========================================

function fecha(v) {

  if (!v) return '—'

  return new Date(v).toLocaleString(
    'es-AR',
    {
      dateStyle: 'short',
      timeStyle: 'short'
    }
  )

}

// ========================================
// FORMATO NUMÉRICO
// ========================================

function num(v) {

  return v == null

    ? '—'

    : v.toLocaleString('es-AR', {
        maximumFractionDigits: 3
      })

}

// ========================================
// FILTROS Y PAGINACIÓN
// ========================================

const buscar = ref('')

const etapa = ref('')

const alerta = ref('')

const criterio = ref('fecha')

const asc = ref(false)

const pagina = ref(1)

const limite = 10

// ========================================
// CRITERIOS DE ORDENAMIENTO
// ========================================

const criterios = {

  fecha: [
    'Recepción',
    o => Date.parse(o.fechaRecepcionInicial)
  ],

  estado: [
    'Estado',
    o => secuencia.indexOf(fase(o))
  ],

  numero: [
    'Nº de orden',
    o => o.numeroOrden
  ],

  camion: [
    'Patente',
    o => o.camion?.patente
  ],

  carga: [
    'Carga actual',
    o => o.ultimaMasaAcomulada
  ],

  temperatura: [
    'Temperatura',
    o => o.ultimaTemperatura
  ],

  caudal: [
    'Caudal',
    o => o.ultimoCaudal
  ]

}

// ========================================
// NORMALIZAR TEXTO PARA BÚSQUEDA
// ========================================

const comparar = new Intl.Collator(
  'es-AR',
  {
    numeric: true,
    sensitivity: 'base'
  }
)

const texto = v => String(v ?? '')
  .normalize('NFD')
  .replace(/\p{M}/gu, '')
  .toLowerCase()

// ========================================
// FILTRAR Y ORDENAR ÓRDENES
// ========================================

const visibles = computed(() => {

  const q = texto(
    buscar.value.trim().replace(/^#/, '')
  )

  const filas = ordenes.value.filter(o =>

    (!etapa.value || fase(o) === etapa.value)

    &&

    (!alerta.value || alarma(o) === alerta.value)

    &&

    [

      o.numeroOrden,

      o.camion?.patente,

      o.cliente?.razonSocial ?? o.cliente,

      o.producto?.nombre ?? o.producto

    ].some(v => texto(v).includes(q))

  )

  const valor = criterios[criterio.value][1]

  return filas.sort((a, b) => {

    const x = valor(a)

    const y = valor(b)

    const vacio = v =>

      v == null ||
      v === '' ||
      Number.isNaN(v)

    // Los valores vacíos se muestran al final

    if (vacio(x) || vacio(y)) {

      return Number(vacio(x)) -
             Number(vacio(y))

    }

    const d =

      typeof x === 'number' &&
      typeof y === 'number'

        ? x - y

        : comparar.compare(x, y)

    return (asc.value ? d : -d)
      || b.id - a.id

  })

})

// ========================================
// CALCULAR PÁGINAS
// ========================================

const paginas = computed(() =>

  Math.max(
    1,
    Math.ceil(visibles.value.length / limite)
  )

)

const filas = computed(() =>

  visibles.value.slice(

    (pagina.value - 1) * limite,

    pagina.value * limite

  )

)

// Volver a la primera página al filtrar

watch(

  [buscar, etapa, alerta, criterio, asc],

  () => {

    pagina.value = 1

  }

)

// Ajustar página cuando cambia el listado

watch(paginas, n => {

  pagina.value = Math.min(
    pagina.value,
    n
  )

})

// ========================================
// LIMPIAR FILTROS
// ========================================

function limpiar() {

  buscar.value = ''

  etapa.value = ''

  alerta.value = ''

  criterio.value = 'fecha'

  asc.value = false

  pagina.value = 1

}

// ========================================
// NAVEGACIÓN AL DETALLE
// ========================================

const destino = o => ({

  name: 'DetalleOrden',

  params: {
    id: o.id
  }

})

</script>

<template>

  <section class="flota">

    <!-- ==================================
         ENCABEZADO
    =================================== -->

    <header class="flota-encabezado">

      <div class="flota-titulo">

        <span class="flota-logo">

          <ClipboardList />

        </span>

        <div>

          <h2>
            Órdenes de carga
          </h2>

          <small
            role="status"
            :class="{ 'flota-error': error }"
          >

            {{
              error

                ? 'Falló la consulta · Reintentando'

                : estadoSocket
            }}

            {{
              hora

                ? ' · Última lectura ' + hora

                : ''
            }}

          </small>

        </div>

      </div>

      <RouterLink

        class="crear"

        :to="{ name: 'CrearOrden' }"

      >

        <Plus :size="17" />

        Crear orden

      </RouterLink>

    </header>

    <!-- ==================================
         TARJETAS DE ESTADOS
    =================================== -->

    <div class="etapas">

      <button

        v-for="([nombre, color], clave) in fases"

        :key="clave"

        :style="{ '--tono': color }"

        :aria-pressed="etapa === clave"

        @click="etapa =
          etapa === clave ? '' : clave"

      >

        {{ nombre }}

        <strong>

          {{
            hora

              ? ordenes.filter(
                  o => fase(o) === clave
                ).length

              : '—'
          }}

        </strong>

      </button>

    </div>

    <!-- ==================================
         PANEL PRINCIPAL
    =================================== -->

    <div class="flota-panel">

      <!-- FILTROS -->

      <div class="filtros">

        <!-- BUSCADOR -->

        <label class="buscar">

          Buscar

          <input

            v-model="buscar"

            type="search"

            placeholder="Orden, patente, cliente o producto"

          >

        </label>

        <!-- FILTRO DE ALARMAS -->

        <label>

          Alarmas

          <select v-model="alerta">

            <option value="">
              Todas
            </option>

            <option value="Pendiente">
              Con pendientes
            </option>

            <option value="Sin pendientes">
              Sin alarmas pendientes
            </option>

            <option value="Sin confirmar">
              Sin confirmar
            </option>

          </select>

        </label>

        <!-- CRITERIO DE ORDENAMIENTO -->

        <label>

          Ordenar por

          <select

            v-model="criterio"

            @change="asc = criterio !== 'fecha'"

          >

            <option

              v-for="(op, k) in criterios"

              :key="k"

              :value="k"

            >

              {{ op[0] }}

            </option>

          </select>

        </label>

        <!-- DIRECCIÓN -->

        <button @click="asc = !asc">

          <component

            :is="asc ? ArrowUp : ArrowDown"

            :size="16"

          />

          {{
            asc
              ? 'Ascendente'
              : 'Descendente'
          }}

        </button>

        <!-- LIMPIAR -->

        <button @click="limpiar">

          Limpiar

        </button>

      </div>

      <!-- ==================================
           TABLA DE ÓRDENES
      =================================== -->

      <div
        v-if="filas.length"
        class="flota-tabla"
      >

        <table>

          <thead>

            <tr>

              <th

                v-for="t in [

                  'Orden',

                  'Estado',

                  'Alarmas',

                  'Camión',

                  'Carga / meta (kg)',

                  'Temp. (°C)',

                  'Densidad (kg/m³)',

                  'Caudal (kg/h)',

                  'ETA',

                  'Recepción'

                ]"

                :key="t"

                scope="col"

              >

                {{ t }}

              </th>

            </tr>

          </thead>

          <tbody>

            <tr

              v-for="o in filas"

              :key="o.id"

              @click="$router.push(destino(o))"

            >

              <!-- NÚMERO DE ORDEN -->

              <td>

                <RouterLink

                  @click.stop

                  :to="destino(o)"

                >

                  #{{ o.numeroOrden }}

                </RouterLink>

              </td>

              <!-- ESTADO -->

              <td>

                <i
                  :style="{
                    background: fases[fase(o)]?.[1]
                  }"
                ></i>

                {{
                  fases[fase(o)]?.[0]
                  ?? o.estado
                }}

              </td>

              <!-- ALARMAS -->

              <td>

                <span :data-alarma="alarma(o)">

                  {{ alarma(o) }}

                </span>

              </td>

              <!-- CAMIÓN -->

              <td>

                {{ o.camion?.patente ?? '—' }}

              </td>

              <!-- PROGRESO DE CARGA -->

              <td>

                {{ num(o.ultimaMasaAcomulada) }}

                /

                {{ num(o.presetKg) }}

                <progress

                  v-if="
                    o.presetKg > 0 &&
                    o.ultimaMasaAcomulada != null
                  "

                  :value="o.ultimaMasaAcomulada"

                  :max="o.presetKg"

                  aria-label="Carga"

                ></progress>

              </td>

              <!-- TEMPERATURA -->

              <td>

                {{ num(o.ultimaTemperatura) }}

              </td>

              <!-- DENSIDAD -->

              <td>

                {{ num(o.ultimaDensidad) }}

              </td>

              <!-- CAUDAL -->

              <td>

                {{ num(o.ultimoCaudal) }}

              </td>

              <!-- TIEMPO RESTANTE -->

              <td>

                {{ eta(o) }}

              </td>

              <!-- FECHA DE RECEPCIÓN -->

              <td>

                {{ fecha(o.fechaRecepcionInicial) }}

              </td>

            </tr>

          </tbody>

        </table>

      </div>

      <!-- ==================================
           SIN RESULTADOS
      =================================== -->

      <p
        v-else
        role="status"
      >

        {{

          error

            ? 'No se pudo actualizar el listado.'

            : !hora

              ? 'Consultando órdenes…'

              : ordenes.length

                ? 'Sin coincidencias.'

                : 'Todavía no hay órdenes registradas.'

        }}

      </p>

      <!-- ==================================
           PAGINACIÓN
      =================================== -->

      <footer

        v-if="hora"

        class="flota-encabezado"

      >

        <small>

          {{ visibles.length }}

          de

          {{ ordenes.length }}

          órdenes

        </small>

        <div

          v-if="paginas > 1"

          class="flota-acciones"

        >

          <button

            :disabled="pagina === 1"

            @click="pagina--"

          >

            Anterior

          </button>

          <span>

            {{ pagina }} / {{ paginas }}

          </span>

          <button

            :disabled="pagina === paginas"

            @click="pagina++"

          >

            Siguiente

          </button>

        </div>

      </footer>

    </div>

  </section>

</template>

<style scoped src="../assets/flota.css"></style>

<style scoped>

/* ========================================
   ENCABEZADO
======================================== */

header {

  background: var(--panel-flota);

  padding: 1rem;

  border-radius: .8rem;

  border: 1px solid var(--borde-flota);

}

/* ========================================
   BOTÓN CREAR ORDEN
======================================== */

.crear {

  display: flex;

  align-items: center;

  gap: .4rem;

  padding: .65rem 1rem;

  color: white;

  background: #0369a1;

  border-radius: .5rem;

  text-decoration: none;

}

/* ========================================
   TARJETAS DE ESTADOS
======================================== */

.etapas {

  display: grid;

  grid-template-columns: repeat(5, 1fr);

  gap: .7rem;

}

.etapas button {

  display: grid;

  text-align: left;

  border-left: 4px solid var(--tono);

  border-radius: .75rem;

  padding: .8rem 1rem;

  font-size: .9rem;

}

.etapas strong {

  font-size: 1.65rem;

  line-height: 1.1;

}

.etapas [aria-pressed=true] {

  outline: 2px solid var(--tono);

}

/* ========================================
   FILTROS
======================================== */

.filtros {

  display: flex;

  gap: .65rem;

  flex-wrap: wrap;

  align-items: end;

  font-size: .9rem;

}

.buscar {

  flex: 1 1 15rem;

  min-width: 0;

}

.buscar input {

  width: 100%;

}

.filtros input,
select,
.filtros button {

  height: 2.65rem;

}

select {

  border: 1px solid var(--borde-flota);

  border-radius: .45rem;

  background: var(--campo-flota);

  color: inherit;

  padding: 0 .55rem;

}

/* ========================================
   TABLA
======================================== */

table {

  white-space: nowrap;

  font-size: .88rem;

}

th,
td {

  padding: .7rem .48rem;

}

th {

  white-space: normal;

  font-size: .78rem;

}

td:last-child {

  white-space: normal;

  min-width: 5.5rem;

}

tbody tr {

  cursor: pointer;

}

tbody tr:hover,
button:hover {

  background: var(--campo-flota);

}

button:disabled {

  cursor: default;

  opacity: .45;

}

td a {

  font-weight: 700;

}

/* ========================================
   INDICADOR DE ESTADO
======================================== */

i {

  display: inline-block;

  width: .55rem;

  height: .55rem;

  border-radius: 50%;

}

/* ========================================
   ALARMAS
======================================== */

[data-alarma] {

  font-size: .8rem;

  padding: .25rem .5rem;

  border-radius: 1rem;

}

[data-alarma="Pendiente"] {

  background: #991b1b;

  color: white;

}

[data-alarma="Sin pendientes"] {

  background: #065f46;

  color: white;

}

/* ========================================
   BARRA DE PROGRESO
======================================== */

progress {

  display: block;

  width: 100%;

  height: 7px;

  margin-top: 5px;

  accent-color: #0eb796;

}

/* ========================================
   RESPONSIVE
======================================== */

@media (max-width: 900px) {

  .etapas {

    grid-template-columns:
      repeat(2, minmax(0, 1fr));

  }

}

</style>