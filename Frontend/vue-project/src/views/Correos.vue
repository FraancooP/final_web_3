<script setup>
import {
  ref,
  computed,
  onMounted
} from 'vue'

import { Mail } from 'lucide-vue-next'

import { toast } from 'vue-sonner'

import api from '@/services/api'

// ========================================
// CONFIGURACIÓN
// ========================================

const ruta = '/configuracion/correos'

const servidor = ref('')

const guardado = ref('')

const texto = ref('')

const ocupado = ref(false)

const error = ref('')

// ========================================
// CANTIDAD DE DESTINATARIOS
// ========================================

const cantidad = computed(() =>

  new Set(

    guardado.value
      .toLowerCase()
      .split(/[,;\r\n]+/)
      .map(s => s.trim())
      .filter(Boolean)

  ).size

)

// ========================================
// CONSULTAR Y GUARDAR
// ========================================

async function actualizar(guardar = false) {

  if (ocupado.value) return

  ocupado.value = true

  error.value = ''

  try {

    const { data } = guardar

      ? await api.put(ruta, {
          destinatarios: texto.value
        })

      : await api.get(ruta)

    servidor.value = data.servidor

    guardado.value =
      data.destinatarios ?? ''

    texto.value = guardado.value

    if (guardar) {

      toast.success(
        'Destinatarios actualizados'
      )

    }

  } catch (e) {

    error.value =

      e.response?.data?.mensaje ||

      (
        guardar

          ? 'No se pudo guardar la lista.'

          : 'No se pudo consultar la configuración.'
      )

  } finally {

    ocupado.value = false

  }
}

onMounted(() => actualizar())
</script>

<template>

  <section class="flota">

    <!-- ==================================
         ENCABEZADO
    =================================== -->

    <header class="flota-titulo">

      <span class="flota-logo">

        <Mail aria-hidden="true" />

      </span>

      <h2>Correos de alarma</h2>

    </header>

    <!-- ==================================
         TARJETAS ESTADÍSTICAS
    =================================== -->

    <dl
      v-if="servidor"
      class="flota-resumen"
    >

      <div class="flota-tarjeta">

        <dt>Destinatarios guardados</dt>

        <dd>{{ cantidad }}</dd>

      </div>

      <div class="flota-tarjeta">

        <dt>Servidor SMTP</dt>

        <dd class="host">

          {{ servidor }}

        </dd>

      </div>

    </dl>

    <!-- ==================================
         FORMULARIO DE CONFIGURACIÓN
    =================================== -->

    <form

      v-if="servidor"

      class="flota-panel"

      @submit.prevent="actualizar(true)"

    >

      <h3>Alarmas de temperatura</h3>

      <p
        v-if="
          ['localhost', '127.0.0.1']
            .includes(servidor)
        "
      >

        Modo local. Consultá los mensajes en Mailpit.

      </p>

      <p v-else>

        Las próximas alarmas podrán enviar
        correos reales.

      </p>

      <!-- SIN CONFIGURACIÓN -->

      <p
        v-if="!cantidad"
        class="flota-error"
      >

        Todavía no hay destinatarios configurados.

      </p>

      <!-- DESTINATARIOS -->

      <label>

        Destinatarios

        <textarea

          v-model="texto"

          required

          rows="6"

          :disabled="ocupado"

          placeholder="operaciones@iw3.test"

          spellcheck="false"

        ></textarea>

      </label>

      <small>

        Una dirección por línea.
        La lista se aplica a todas las órdenes.

      </small>

      <!-- BOTONES -->

      <div class="flota-acciones">

        <button

          class="accion-principal"

          type="submit"

          :disabled="
            ocupado ||
            !texto.trim() ||
            texto === guardado
          "

        >

          Guardar cambios

        </button>

        <button

          type="button"

          :disabled="
            ocupado ||
            texto === guardado
          "

          @click="
            texto = guardado;
            error = ''
          "

        >

          Descartar cambios

        </button>

      </div>

    </form>

    <!-- ==================================
         ESTADOS
    =================================== -->

    <p
      v-if="ocupado"
      role="status"
    >

      Actualizando…

    </p>

    <p
      v-if="error"
      class="flota-error"
      role="alert"
    >

      {{ error }}

      <button
        v-if="!servidor"
        @click="actualizar()"
      >

        Reintentar

      </button>

    </p>

  </section>

</template>

<style scoped src="../assets/flota.css"></style>

<style scoped>

textarea {

  width: 100%;

  resize: vertical;

  font: inherit;

  padding: .8rem;

  line-height: 1.7;

  border-radius: .6rem;

  background: var(--campo-flota);

  color: inherit;

  border: 1px solid var(--borde-flota);

}

.flota-tarjeta .host {

  font-size: 1.2rem;

  overflow-wrap: anywhere;

}

h3 {

  font-weight: 700;

}

</style>