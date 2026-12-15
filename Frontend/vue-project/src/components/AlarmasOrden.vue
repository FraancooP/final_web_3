<script setup>
import {
  ref,
  onMounted,
  onUnmounted
} from 'vue'

import { toast } from 'vue-sonner'

import api from '@/services/api'
import auth from '@/services/authService'

import {
  aceptarAlarma
} from '@/services/alarmaService'

import {
  observarTablero
} from '@/services/medicionesSocket'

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
// USUARIO ACTUAL
// ========================================

const admin =
  auth.getCurrentUser()?.rol === 'ADMIN'

// ========================================
// VARIABLES REACTIVAS
// ========================================

const filas = ref(null)
const notas = ref({})
const guardando = ref(false)
const error = ref(false)

// ========================================
// FORMATO DE FECHA
// ========================================

const fecha = valor =>
  new Date(valor).toLocaleString('es-AR')

// ========================================
// CONSULTAR HISTORIAL
// ========================================

const consulta = crearSincronizacion(

  async signal => {

    const { data } = await api.get(
      '/alarmas/orden/' + props.ordenId,
      {
        signal,
        timeout: 10000
      }
    )

    if (signal.aborted) {
      return
    }

    filas.value = data
    error.value = false

  },

  () => {
    error.value = true
  }

)

// ========================================
// WEBSOCKET
// ========================================

let salir

onMounted(() => {

  salir = observarTablero({

    sincronizar: consulta.actualizar,

    cambio(evento) {

      if (
        evento.tipo === 'ALARMAS' &&
        (
          evento.ordenId == null ||
          String(evento.ordenId) ===
            String(props.ordenId)
        )
      ) {

        consulta.actualizar()

      }

    }

  })

  consulta.actualizar()

})

// ========================================
// LIMPIAR SUSCRIPCIONES
// ========================================

onUnmounted(() => {

  salir?.()

  consulta.cancelar()

})

// ========================================
// ACEPTAR ALARMA
// ========================================

async function aceptar(id) {

  if (guardando.value) {
    return
  }

  guardando.value = true

  try {

    await aceptarAlarma(
      id,
      notas.value[id]
    )

    delete notas.value[id]

    toast.success('Alarma aceptada')

  } catch (e) {

    if (
      [404, 409].includes(
        e.response?.status
      )
    ) {

      toast.info(
        'La alarma ya no está pendiente'
      )

    } else {

      toast.error(
        'No se pudo confirmar la aceptación'
      )

    }

  } finally {

    await consulta.actualizar()

    guardando.value = false

  }

}

</script>

<template>

  <section class="flota historial">

    <div class="flota-panel">

      <!-- ENCABEZADO -->

      <h2>Alarmas de temperatura</h2>

      <!-- ERROR -->

      <p
        v-if="error"
        role="alert"
      >
        Historial sin actualizar.
        Reintentando…
      </p>

      <!-- CARGANDO -->

      <p v-else-if="!filas">
        Consultando alarmas…
      </p>

      <!-- SIN ALARMAS -->

      <p v-else-if="!filas.length">
        Esta orden todavía no registró alarmas.
      </p>

      <!-- HISTORIAL -->

      <div class="registros">

        <article
          v-for="a in filas"
          :key="a.id"
          :class="{
            pendiente: !a.fechaAceptacion
          }"
        >

          <strong>

            {{
              a.fechaAceptacion
                ? 'Aceptada'
                : 'Pendiente'
            }}

            · {{ a.temperatura }} °C

          </strong>

          <span>

            · Umbral {{ a.umbral }} °C

            · {{ fecha(a.deteccion) }}

          </span>

          <!-- INFORMACIÓN DE ACEPTACIÓN -->

          <p v-if="a.fechaAceptacion">

            {{
              a.usuario ||
              'Usuario sin identificar'
            }}

            · {{ fecha(a.fechaAceptacion) }}

            {{
              a.observacion
                ? ' · ' + a.observacion
                : ''
            }}

          </p>

          <!-- FORMULARIO DE ACEPTACIÓN -->

          <form
            v-else-if="admin"
            class="flota-acciones"
            @submit.prevent="aceptar(a.id)"
          >

            <input
              v-model="notas[a.id]"
              maxlength="500"
              aria-label="Observación"
              placeholder="Observación opcional"
            >

            <button
              type="submit"
              class="accion-principal"
              :disabled="guardando"
            >

              Aceptar alarma

            </button>

          </form>

        </article>

      </div>

    </div>

  </section>

</template>

<style scoped src="../assets/flota.css"></style>

<style scoped>

.historial {
  margin-block: 1rem;
}

.registros {
  max-height: 18rem;
  overflow: auto;
}

article {
  padding: 0.7rem;
  margin-bottom: 0.5rem;
  border-left: 4px solid #10b981;
  background: var(--campo-flota);
  overflow-wrap: anywhere;
}

.pendiente {
  border-color: #f97316;
}

form {
  margin-top: 0.6rem;
}

</style>