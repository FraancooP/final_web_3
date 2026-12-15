<script setup>
import {
  ref,
  computed,
  onMounted,
  onUnmounted
} from 'vue'

import { Package } from 'lucide-vue-next'

import { toast } from 'vue-sonner'

import servicio from '@/services/productoService'

import auth from '@/services/authService'

// ========================================
// PERMISOS
// ========================================

const admin =
  auth.getCurrentUser()?.rol === 'ADMIN'

// ========================================
// VARIABLES REACTIVAS
// ========================================

const filas = ref([])
const buscar = ref('')

const cargando = ref(true)
const guardando = ref(false)

const error = ref('')
const aviso = ref('')

const modal = ref(null)
const modo = ref('')
const ficha = ref({})

const ctrl = new AbortController()

const formato = new Intl.NumberFormat('es-AR', {
  maximumSignificantDigits: 10
})

// ========================================
// BUSCADOR
// ========================================

const visibles = computed(() => {

  const q = buscar.value
    .trim()
    .toLowerCase()

  return filas.value.filter(p =>

    [
      p.codigoExterno,
      p.nombre,
      p.descripcion
    ].some(v =>

      String(v ?? '')
        .toLowerCase()
        .includes(q)

    )

  )
})

// ========================================
// ESTADÍSTICAS
// ========================================

const conDensidad = computed(() =>

  filas.value.filter(
    p => p.densidadReferenciaKgL > 0
  ).length

)

// ========================================
// OBTENER PRODUCTOS
// ========================================

async function cargar() {

  cargando.value = true
  error.value = ''

  try {

    const { data } =
      await servicio.getProductos(ctrl.signal)

    if (!Array.isArray(data)) {
      throw new Error()
    }

    filas.value = data

  } catch {

    if (!ctrl.signal.aborted) {

      error.value =
        'No se pudo actualizar el listado.'

    }

  } finally {

    cargando.value = false

  }
}

onMounted(cargar)

onUnmounted(() => ctrl.abort())

// ========================================
// ABRIR FORMULARIO
// ========================================

function abrir(accion, p = {}) {

  if (!admin || guardando.value) return

  ficha.value = { ...p }

  modo.value = accion

  aviso.value = ''

  modal.value.showModal()
}

// ========================================
// CONFIRMAR OPERACIÓN
// ========================================

async function confirmar() {

  if (!admin || guardando.value) return

  const f = ficha.value

  const valor = f.densidadReferenciaKgL

  const densidad =
    valor == null || valor === ''
      ? null
      : Number(valor)

  aviso.value = ''

  // Validar temperatura

  if (
    modo.value !== 'Eliminar' &&
    !Number.isFinite(f.umbralTemperatura)
  ) {

    aviso.value = 'Ingresá un umbral válido.'

    return

  }

  // Validar densidad

  if (

    ['Nuevo', 'Editar'].includes(modo.value) &&

    densidad != null &&

    (
      !Number.isFinite(densidad) ||
      densidad <= 0
    )

  ) {

    aviso.value =
      'La densidad debe ser positiva o quedar vacía.'

    return

  }

  // Preparar datos

  const datos = {

    codigoExterno: f.codigoExterno,

    nombre: f.nombre,

    descripcion: f.descripcion ?? '',

    umbralTemperatura: f.umbralTemperatura,

    densidadReferenciaKgL: densidad

  }

  guardando.value = true

  try {

    switch (modo.value) {

      case 'Nuevo':

        await servicio.crear(datos)

        break

      case 'Editar':

        await servicio.editar(f.id, datos)

        break

      case 'Umbral':

        await servicio.umbral(
          f.id,
          f.umbralTemperatura
        )

        break

      case 'Eliminar':

        await servicio.eliminar(f.id)

        break

      default:

        return

    }

    if (ctrl.signal.aborted) return

    modal.value.close()

    toast.success(

      modo.value === 'Eliminar'

        ? 'Producto eliminado'

        : 'Producto guardado'

    )

    buscar.value = ''

    await cargar()

  } catch (e) {

    aviso.value =

      e.response?.data?.mensaje ||

      (
        e.response?.status === 403

          ? 'Tu cuenta no tiene permiso.'

          : 'No se pudo completar la operación.'
      )

  } finally {

    guardando.value = false

  }
}
</script>

<template>

  <section class="flota">

    <!-- ==================================
         ENCABEZADO
    =================================== -->

    <header class="flota-encabezado">

      <div class="flota-titulo">

        <span class="flota-logo">

          <Package aria-hidden="true" />

        </span>

        <h2>Productos</h2>

      </div>

      <button
        v-if="admin"
        class="accion-principal"
        :disabled="guardando || cargando"
        @click="abrir('Nuevo')"
      >

        + Nuevo producto

      </button>

    </header>

    <!-- ==================================
         TARJETAS ESTADÍSTICAS
    =================================== -->

    <dl
      v-if="!cargando && !error"
      class="flota-resumen"
    >

      <div class="flota-tarjeta">

        <dt>Total de productos</dt>

        <dd>{{ filas.length }}</dd>

      </div>

      <div class="flota-tarjeta">

        <dt>Con densidad de referencia</dt>

        <dd>{{ conDensidad }}</dd>

      </div>

    </dl>

    <!-- ==================================
         BUSCADOR Y TABLA
    =================================== -->

    <article class="flota-panel">

      <div class="flota-encabezado">

        <input
          type="search"
          v-model="buscar"
          aria-label="Buscar producto"
          placeholder="Buscar por código, nombre o descripción"
        >

        <button
          @click="cargar"
          :disabled="cargando || guardando"
        >

          Actualizar

        </button>

      </div>

      <!-- ERROR -->

      <p
        v-if="error"
        role="alert"
        class="flota-error"
      >

        {{ error }}

      </p>

      <!-- CARGANDO -->

      <p
        v-else-if="cargando"
        role="status"
      >

        Consultando productos…

      </p>

      <!-- SIN RESULTADOS -->

      <p v-else-if="!visibles.length">

        {{
          filas.length

            ? 'Sin coincidencias'

            : 'Todavía no hay productos registrados.'
        }}

      </p>

      <!-- TABLA -->

      <div v-else class="flota-tabla">

        <table>

          <thead>

            <tr>

              <th>Código</th>

              <th>Producto</th>

              <th>Descripción</th>

              <th class="numero">
                Umbral (°C)
              </th>

              <th class="numero">
                Densidad ref. (kg/L)
              </th>

              <th v-if="admin">
                Acciones
              </th>

            </tr>

          </thead>

          <tbody>

            <tr
              v-for="p in visibles"
              :key="p.id"
            >

              <td>

                {{ p.codigoExterno }}

              </td>

              <th scope="row">

                {{ p.nombre }}

              </th>

              <td>

                {{ p.descripcion || '—' }}

              </td>

              <td class="numero">

                {{
                  p.umbralTemperatura == null

                    ? 'Sin configurar'

                    : formato.format(
                        p.umbralTemperatura
                      )
                }}

              </td>

              <td class="numero">

                {{
                  p.densidadReferenciaKgL == null

                    ? 'Sin dato'

                    : formato.format(
                        p.densidadReferenciaKgL
                      )
                }}

              </td>

              <!-- ACCIONES ADMINISTRADOR -->

              <td v-if="admin">

                <div class="flota-acciones">

                  <button

                    v-for="a in [
                      'Editar',
                      'Umbral',
                      'Eliminar'
                    ]"

                    :key="a"

                    :class="{
                      peligro: a === 'Eliminar'
                    }"

                    :disabled="guardando"

                    @click="abrir(a, p)"

                  >

                    {{ a }}

                  </button>

                </div>

              </td>

            </tr>

          </tbody>

        </table>

      </div>

    </article>

    <!-- ==================================
         VENTANA MODAL
    =================================== -->

    <dialog

      v-if="admin"

      ref="modal"

      aria-labelledby="tituloProducto"

      @cancel="guardando && $event.preventDefault()"

    >

      <form
        class="flota-panel"
        @submit.prevent="confirmar"
      >

        <h3 id="tituloProducto">

          {{ modo }}

          ·

          {{ ficha.nombre || 'Producto' }}

        </h3>

        <fieldset :disabled="guardando">

          <!-- CONFIRMACIÓN DE ELIMINACIÓN -->

          <p v-if="modo === 'Eliminar'">

            ¿Eliminar el producto

            {{ ficha.codigoExterno }}?

            Esta acción es permanente.

          </p>

          <template v-else>

            <template v-if="modo !== 'Umbral'">

              <!-- CÓDIGO EXTERNO -->

              <label>

                Código externo

                <input
                  required
                  maxlength="50"
                  v-model.trim="ficha.codigoExterno"
                >

              </label>

              <!-- NOMBRE -->

              <label>

                Nombre

                <input
                  required
                  maxlength="255"
                  v-model.trim="ficha.nombre"
                >

              </label>

              <!-- DESCRIPCIÓN -->

              <label>

                Descripción

                <textarea
                  rows="3"
                  v-model.trim="ficha.descripcion"
                ></textarea>

              </label>

              <!-- DENSIDAD -->

              <label>

                Densidad de referencia (kg/L, opcional)

                <input
                  type="number"
                  step="any"
                  min="0"
                  placeholder="Ej. 0,58"
                  v-model.number="ficha.densidadReferenciaKgL"
                >

              </label>

              <small>

                Dejá el campo vacío si no conocés
                la densidad.

              </small>

            </template>

            <!-- UMBRAL DE TEMPERATURA -->

            <label>

              Umbral de alarma (°C)

              <input
                type="number"
                step="any"
                required
                v-model.number="ficha.umbralTemperatura"
              >

            </label>

          </template>

          <!-- ERROR DEL FORMULARIO -->

          <p
            v-if="aviso"
            role="alert"
            class="flota-error"
          >

            {{ aviso }}

          </p>

          <!-- BOTONES -->

          <div class="flota-acciones">

            <button
              type="button"
              @click="modal.close()"
            >

              Cancelar

            </button>

            <button

              type="submit"

              :class="
                modo === 'Eliminar'

                  ? 'borrar'

                  : 'accion-principal'
              "

            >

              {{
                guardando

                  ? 'Procesando…'

                  : modo === 'Eliminar'

                    ? 'Eliminar'

                    : 'Guardar'
              }}

            </button>

          </div>

        </fieldset>

      </form>

    </dialog>

  </section>

</template>

<style scoped src="../assets/flota.css"></style>

<style scoped>

/* ========================================
   VENTANA MODAL
======================================== */

dialog {

  margin: auto;

  padding: 0;

  width: min(460px, 94vw);

  background: var(--panel-flota);

  color: inherit;

  border: 0;

  border-radius: .85rem;

  box-shadow: 0 20px 60px #0004;

}

dialog::backdrop {

  background: #020817aa;

  backdrop-filter: blur(4px);

}

/* ========================================
   CAMPOS
======================================== */

textarea {

  background: var(--campo-flota);

  color: inherit;

  padding: .6rem;

  border: 1px solid var(--borde-flota);

  border-radius: .45rem;

  resize: vertical;

}

/* ========================================
   TABLA
======================================== */

table {

  font-size: .9rem;

}

td,
th,
h3 {

  overflow-wrap: anywhere;

}

th.numero,
td.numero {

  white-space: nowrap;

}

td .flota-acciones {

  flex-wrap: nowrap;

  gap: .3rem;

}

td button {

  padding: .4rem .55rem;

}

/* ========================================
   ELIMINACIÓN
======================================== */

.peligro {

  color: #dc354c;

}

html[data-tema="oscuro"] .peligro {

  color: #fda4af;

}

.borrar {

  background: #be123c;

  color: white;

}

</style>