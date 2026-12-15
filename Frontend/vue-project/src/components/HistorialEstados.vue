<script setup>
import {
  ref,
  onMounted,
  onUnmounted
} from 'vue'

import { History } from 'lucide-vue-next'

import api from '@/services/api'

import {
  crearSincronizacion
} from '@/services/sincronizacion'

// ========================================
// PROPIEDADES
// ========================================

const props = defineProps({
  ordenId: {
    type: [Number, String],
    required: true
  }
})

// ========================================
// VARIABLES
// ========================================

const filas = ref(null)

const error = ref(false)

// ========================================
// NOMBRES DE ESTADOS
// ========================================

const titulos = {
  PENDIENTE_PESAJE_INICIAL: 'Orden recibida',

  CON_PESAJE_INICIAL: 'Pesaje inicial',

  CERRADA_PARA_CARGAR: 'Carga cerrada',

  FINALIZADA: 'Orden finalizada'
}

// ========================================
// CONSULTAR AUDITORÍA
// ========================================

const consulta = crearSincronizacion(

  async signal => {

    const { data } = await api.get(
      '/ordenes/' + props.ordenId + '/estados',
      {
        signal,
        timeout: 10000
      }
    )

    if (signal.aborted) return

    filas.value = data

    error.value = false

  },

  () => {
    error.value = true
  }

)

// ========================================
// CICLO DE VIDA
// ========================================

onMounted(consulta.actualizar)

onUnmounted(consulta.cancelar)

</script>

<template>

  <section class="flota auditoria">

    <div class="flota-panel">

      <!-- ENCABEZADO -->

      <div class="flota-titulo">

        <History
          :size="22"
          aria-hidden="true"
        />

        <h2>
          Historial de estados
        </h2>

      </div>

      <!-- ERROR -->

      <p
        v-if="error"
        role="alert"
      >
        No se pudo cargar el historial.
        Reintentando…
      </p>

      <!-- CONSULTANDO -->

      <p v-else-if="!filas">
        Consultando estados…
      </p>

      <!-- SIN REGISTROS -->

      <p v-else-if="!filas.length">
        Esta orden todavía no tiene cambios auditados.
      </p>

      <!-- HISTORIAL -->

      <template v-else>

        <small v-if="filas[0].anterior">
          Historial parcial. La orden ya existía
          cuando comenzó la auditoría.
        </small>

        <ol>

          <li
            v-for="c in filas"
            :key="c.id"
          >

            <!-- ESTADO -->

            <strong>

              {{ titulos[c.nuevo] || c.nuevo }}

            </strong>

            <!-- FECHA Y HORA -->

            <time :datetime="c.fecha">

              {{
                new Date(c.fecha)
                  .toLocaleString('es-AR')
              }}

            </time>

            <!-- RESPONSABLE -->

            <span>

              {{ c.proceso }}

              ·

              {{ c.usuario || 'Proceso automático' }}

            </span>

            <!-- OBSERVACIÓN -->

            <small v-if="c.observacion">

              {{ c.observacion }}

            </small>

          </li>

        </ol>

      </template>

    </div>

  </section>

</template>

<style scoped src="../assets/flota.css"></style>

<style scoped>

/* ========================================
   CONTENEDOR
======================================== */

.auditoria {
  margin-block: 1rem;
}

/* ========================================
   DISTRIBUCIÓN DE ESTADOS
======================================== */

ol {

  display: grid;

  gap: .75rem;

  margin: 0;

  padding: 0;

  list-style: none;

  grid-template-columns:
    repeat(
      auto-fit,
      minmax(min(100%, 13rem), 1fr)
    );

}

/* ========================================
   TARJETAS
======================================== */

li {

  display: grid;

  gap: .35rem;

  padding: .85rem;

  font-size: .9rem;

  border-radius: .6rem;

  border-top:
    3px solid var(--borde-flota);

  background: var(--campo-flota);

  overflow-wrap: anywhere;

}

/* ========================================
   ÚLTIMO ESTADO
======================================== */

li:last-child {

  border-color: var(--marca-flota);

}

/* ========================================
   TÍTULO DEL ESTADO
======================================== */

strong {

  color: var(--marca-flota);

}

</style>