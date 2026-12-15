<script setup>
import { computed, ref, watch } from 'vue'
import { Line } from 'vue-chartjs'
import 'chart.js/auto'

// ========================================
// DATOS RECIBIDOS DESDE DETALLE ORDEN
// ========================================

const props = defineProps({
  datos: {
    type: Array,
    required: true
  }
})

// ========================================
// PAGINACIÓN
// ========================================

const pagina = ref(1)
const limite = ref(30)

const total = computed(() => props.datos.length)

const paginas = computed(() =>
  Math.max(1, Math.ceil(total.value / 5))
)

watch(paginas, n => {
  pagina.value = Math.min(pagina.value, n)
})

// Mostrar primero las mediciones más recientes

const filas = computed(() => {
  const fin = total.value - (pagina.value - 1) * 5

  return props.datos
    .slice(Math.max(0, fin - 5), fin)
    .reverse()
})

// ========================================
// CANTIDAD DE MEDICIONES EN LOS GRÁFICOS
// ========================================

const visibles = computed(() =>
  limite.value
    ? props.datos.slice(-limite.value)
    : props.datos
)

// ========================================
// CONFIGURACIÓN DE VARIABLES
// ========================================

const series = [
  [
    'masaAcumulada',
    'Masa acumulada',
    'kg',
    '#14b8a6'
  ],
  [
    'temperatura',
    'Temperatura',
    '°C',
    '#f97316'
  ],
  [
    'caudal',
    'Caudal',
    'kg/h',
    '#0ea5e9'
  ],
  [
    'densidad',
    'Densidad',
    'kg/m³',
    '#a78bfa'
  ]
]

// ========================================
// FORMATO DE NÚMEROS Y FECHAS
// ========================================

const formato = new Intl.NumberFormat('es-AR', {
  maximumFractionDigits: 4
})

const num = v =>
  v == null ? '—' : formato.format(v)

const fecha = ms =>
  new Date(ms).toLocaleString('es-AR', {
    hour12: false
  })

const hora = ms =>
  new Date(ms).toLocaleTimeString('es-AR', {
    hour12: false
  })

// ========================================
// GENERACIÓN DE GRÁFICOS
// ========================================

const graficos = computed(() =>
  series.map(([campo, titulo, unidad, color]) => ({
    campo,
    titulo,
    unidad,
    color,

    valor: num(visibles.value.at(-1)?.[campo]),

    data: {
      datasets: [
        {
          label: titulo,

          borderColor: color,

          borderWidth: 2,

          backgroundColor: color + '18',

          fill: 'start',

          pointRadius:
            visibles.value.length <= 30 ? 2.5 : 0,

          pointHoverRadius: 5,

          data: visibles.value.map(m => ({
            x: m.estampaTiempo,
            y: m[campo]
          }))
        }
      ]
    }
  }))
)

// ========================================
// OPCIONES GENERALES DE CHART.JS
// ========================================

const opciones = computed(() => {

  const inicio = visibles.value[0]?.estampaTiempo

  const fin = visibles.value.at(-1)?.estampaTiempo

  return {
    responsive: true,

    maintainAspectRatio: false,

    animation: false,

    interaction: {
      intersect: false,
      mode: 'nearest',
      axis: 'x'
    },

    plugins: {

      legend: {
        display: false
      },

      tooltip: {
        callbacks: {

          title: items =>
            fecha(items[0].parsed.x),

          label: item =>
            item.dataset.label +
            ': ' +
            num(item.parsed.y)
        }
      }
    },

    scales: {

      x: {

        type: 'linear',

        ...(inicio === fin && inicio != null
          ? {
              min: inicio - 5000,
              max: inicio + 5000
            }
          : {}),

        ticks: {
          callback: hora,
          maxTicksLimit: 4,
          color: '#8497b1'
        },

        grid: {
          color: '#8497b122'
        }
      },

      y: {

        ticks: {
          maxTicksLimit: 6,
          color: '#8497b1'
        },

        grid: {
          color: '#8497b133'
        }
      }
    }
  }
})
</script>

<template>

  <section class="flota historial">

    <!-- ==================================
         ENCABEZADO
    =================================== -->

    <header class="flota-encabezado">

      <h2>Historial de mediciones</h2>

      <span>
        {{ total }}
        {{ total === 1 ? 'registro' : 'registros' }}
      </span>

    </header>

    <!-- ==================================
         TABLA DE MEDICIONES
    =================================== -->

    <div class="flota-panel">

      <div class="flota-tabla">

        <table aria-label="Mediciones de la orden">

          <thead>

            <tr>

              <th>Fecha y hora</th>

              <th
                v-for="[campo, titulo, unidad] in series"
                :key="campo"
                class="numero"
              >
                {{ titulo }} ({{ unidad }})
              </th>

            </tr>

          </thead>

          <tbody>

            <tr
              v-for="(m, i) in filas"
              :key="m.id ?? i"
            >

              <td>
                {{ fecha(m.estampaTiempo) }}
              </td>

              <td
                v-for="[campo] in series"
                :key="campo"
                class="numero"
              >
                {{ num(m[campo]) }}
              </td>

            </tr>

          </tbody>

        </table>

      </div>

      <!-- PAGINACIÓN -->

      <div class="flota-acciones">

        <button
          :disabled="pagina === 1"
          @click="pagina--"
        >
          Anterior
        </button>

        Página {{ pagina }} de {{ paginas }}

        <button
          :disabled="pagina >= paginas"
          @click="pagina++"
        >
          Siguiente
        </button>

      </div>

    </div>

    <!-- ==================================
         SELECTOR DE MEDICIONES
    =================================== -->

    <div class="flota-encabezado">

      <h3>Evolución de la carga</h3>

      <div class="flota-acciones">

        <button
          v-for="n in [30, 100, 0]"
          :key="n"
          :class="{
            'accion-principal': limite === n
          }"
          :aria-pressed="limite === n"
          @click="limite = n"
        >

          {{ n ? 'Últimas ' + n : 'Todas' }}

        </button>

      </div>

    </div>

    <!-- ==================================
         GRÁFICOS EN TIEMPO REAL
    =================================== -->

    <div class="graficos">

      <article
        v-for="g in graficos"
        :key="g.campo"
        class="flota-panel"
      >

        <div class="flota-encabezado">

          <strong>
            {{ g.titulo }}
          </strong>

          <b
            class="numero"
            :style="{
              borderLeft: '3px solid ' + g.color
            }"
          >
            {{ g.valor }} {{ g.unidad }}
          </b>

        </div>

        <div class="lienzo">

          <Line
            :data="g.data"
            :options="opciones"
            :aria-label="g.titulo + ' en ' + g.unidad"
          />

        </div>

      </article>

    </div>

  </section>

</template>

<style scoped src="../assets/flota.css"></style>

<style scoped>

.historial {
  margin-block: 1.5rem;
}

.graficos {
  display: grid;
  gap: 1rem;
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.lienzo {
  position: relative;
  height: 220px;
  min-width: 0;
}

b.numero {
  padding-left: .6rem;
  font-size: 1.2rem;
}

td,
th {
  white-space: nowrap;
}

button:disabled {
  cursor: default;
  opacity: .5;
}

@media (max-width: 800px) {

  .graficos {
    grid-template-columns: minmax(0, 1fr);
  }

}

</style>