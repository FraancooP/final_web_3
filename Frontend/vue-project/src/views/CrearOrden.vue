<script setup>
import { computed, inject, onMounted, reactive, ref } from "vue";

import { useRouter } from "vue-router";

import { ClipboardList } from "lucide-vue-next";

import { toast } from "vue-sonner";

import { listarCamiones } from "@/services/camionService";
import { listarCisternas } from "@/services/cisternaService";
import { listarChoferes } from "@/services/choferService";

import productoService from "@/services/productoService";
import ordenService from "@/services/ordenService";

// ========================================
// NAVEGACIÓN Y ALARMAS
// ========================================

const router = useRouter();

const ubicarPanelAlarmas = inject("ubicarPanelAlarmas");

// ========================================
// DATOS DEL BACKEND
// ========================================

const camiones = ref([]);
const choferes = ref([]);
const productos = ref([]);
const cisternas = ref([]);

// ========================================
// ESTADOS DE LA PANTALLA
// ========================================
const cargando = ref(true);
const enviando = ref(false);
const creada = ref(false);

const errorLista = ref("");
const errorAlta = ref("");

// ========================================
// FORMULARIO
// ========================================

const pedido = reactive({
  numero: "",
  turno: "",
  preset: "",
  codigoCliente: "",
  razonSocial: "",
  contacto: "",
  camion: null,
  chofer: null,
  producto: null,
});

// ========================================
// CISTERNAS DEL CAMIÓN SELECCIONADO
// ========================================

const cisternasCamion = computed(() => {
  if (!pedido.camion) {
    return [];
  }

  return cisternas.value.filter(
    (cisterna) => cisterna.patente === pedido.camion.patente,
  );
});

const litros = new Intl.NumberFormat("es-AR");
// ========================================
// DENSIDAD Y VOLUMEN ESTIMADO
// ========================================

const formatoDensidad = new Intl.NumberFormat("es-AR", {
  maximumSignificantDigits: 10,
});

const volumenEstimado = computed(() => {
  const kg = Number(pedido.preset);

  const densidad = Number(pedido.producto?.densidadReferenciaKgL);

  if (!(kg > 0 && densidad > 0)) {
    return null;
  }

  const volumen = kg / densidad;

  return Number.isFinite(volumen) ? volumen : null;
});

// ========================================
// CARGAR INFORMACIÓN DESDE EL BACKEND
// ========================================

async function cargar() {
  cargando.value = true;
  errorLista.value = "";

  try {
    const [vehiculos, conductores, respuesta, tanques] = await Promise.all([
      listarCamiones(),
      listarChoferes(),
      productoService.getProductos(),
      listarCisternas(),
    ]);

    camiones.value = vehiculos;
    choferes.value = conductores;
    productos.value = respuesta.data;
    cisternas.value = tanques;
  } catch {
    errorLista.value = "No se pudieron cargar los datos del formulario.";
  } finally {
    cargando.value = false;
  }
}

// ========================================
// IDENTIFICADORES DE INTEGRACIÓN CLI1
// ========================================

function codigoCli1(entidad) {
  if (entidad.idCli1) {
    return String(entidad.idCli1).trim();
  }

  return String(entidad.codigoExterno ?? "")
    .trim()
    .replace(/^CLI1-/, "");
}

// ========================================
// CREAR ORDEN
// ========================================

async function guardar() {
  if (enviando.value || creada.value) {
    return;
  }

  const { camion, chofer, producto } = pedido;

  if (!camion || !chofer || !producto) {
    return;
  }

  // Validar cliente

  if (!pedido.codigoCliente || !pedido.razonSocial) {
    errorAlta.value = "Completá el código y la razón social del cliente.";

    return;
  }

  // Validar códigos externos

  if (![camion, chofer, producto].every(codigoCli1)) {
    errorAlta.value = "Falta el código externo del camión, chofer o producto.";

    return;
  }

  // El deserializador CLI1 utiliza el documento

  if (!String(chofer.documento ?? "").trim()) {
    errorAlta.value = "CLI1 requiere un chofer con documento.";

    return;
  }

  errorAlta.value = "";
  enviando.value = true;

  try {
    // Construir el JSON esperado por CLI1

    await ordenService.crearOrden({
      numero: String(pedido.numero),

      presetKg: pedido.preset,

      fechaCargaPrevista: pedido.turno,

      cliente: {
        id: pedido.codigoCliente,
        razonSocial: pedido.razonSocial,
        contacto: pedido.contacto,
      },

      camion: {
        id: codigoCli1(camion),
        patente: camion.patente,
        descripcion: camion.descripcion,
      },

      chofer: {
        id: codigoCli1(chofer),
        nombre: chofer.nombre,
        apellido: chofer.apellido,
        documento: chofer.documento,
      },

      producto: {
        id: codigoCli1(producto),
        nombre: producto.nombre,
        descripcion: producto.descripcion,
      },
    });

    creada.value = true;
  } catch (error) {
    const estado = error.response?.status;

    const mensaje = String(
      error.response?.data?.mensaje ?? error.response?.data ?? "",
    );

    if (estado === 409 || /ya existe la orden/i.test(mensaje)) {
      errorAlta.value =
        "Conflicto al guardar. Revisá el número de orden y los códigos externos.";
    } else if (estado === 403) {
      errorAlta.value = "Tu cuenta no tiene permiso para crear órdenes.";
    } else {
      errorAlta.value =
        "No se pudo confirmar el alta. Revisá el listado antes de reintentar.";
    }

    return;
  } finally {
    enviando.value = false;
  }

  toast.success("Orden " + pedido.numero + " creada");

  await router.push({
    name: "Ordenes",
  });
}

// ========================================
// INICIALIZACIÓN
// ========================================

onMounted(cargar);
</script>

<template>
  <main class="flota pagina-orden">
    <!-- PANEL GLOBAL DE ALARMAS -->

    <div :ref="ubicarPanelAlarmas"></div>

    <!-- ==================================
         ENCABEZADO
    =================================== -->

    <header class="flota-encabezado">
      <div class="flota-titulo">
        <span class="flota-logo">
          <ClipboardList :size="25" aria-hidden="true" />
        </span>

        <h2>Crear orden de carga</h2>
      </div>

      <RouterLink :to="{ name: 'Ordenes' }"> Volver a órdenes </RouterLink>
    </header>

    <!-- ==================================
         ESTADO DE CARGA
    =================================== -->

    <p v-if="cargando" class="flota-panel" role="status">Cargando datos…</p>

    <div v-else-if="errorLista" class="flota-panel" role="alert">
      {{ errorLista }}

      <div>
        <button type="button" @click="cargar">Reintentar</button>
      </div>
    </div>

    <!-- ==================================
         FORMULARIO PRINCIPAL
    =================================== -->

    <form v-else class="flota-panel" @submit.prevent="guardar">
      <fieldset :disabled="enviando || creada">
        <!-- DATOS DE LA ORDEN -->

        <h3>Pedido</h3>

        <div class="flota-campos">
          <label>
            Número de orden

            <input
              v-model.number="pedido.numero"
              type="number"
              min="1"
              max="2147483647"
              step="1"
              required
            />
          </label>

          <label>
            Turno de carga

            <input v-model="pedido.turno" type="datetime-local" required />
          </label>

          <label>
            Preset (kg)

            <input
              v-model.number="pedido.preset"
              type="number"
              min="1"
              max="2147483647"
              step="1"
              required
            />
          </label>
        </div>

        <!-- ==================================
             DATOS DEL CLIENTE
        =================================== -->

        <h3>Cliente</h3>

        <div class="flota-campos">
          <label>
            Código del cliente en CLI1

            <input
              v-model.trim="pedido.codigoCliente"
              maxlength="45"
              placeholder="Ej. C001"
              required
            />
          </label>

          <label>
            Razón social

            <input v-model.trim="pedido.razonSocial" maxlength="50" required />
          </label>

          <label>
            Contacto (opcional)

            <input v-model.trim="pedido.contacto" maxlength="100" />
          </label>
        </div>

        <!-- ==================================
             TRANSPORTE Y PRODUCTO
        =================================== -->

        <h3>Transporte y producto</h3>

        <div class="flota-campos">
          <!-- CAMIÓN -->

          <label>
            Camión

            <select v-model="pedido.camion" required>
              <option disabled :value="null">Elegí un camión</option>

              <option
                v-for="camion in camiones"
                :key="camion.id"
                :value="camion"
              >
                {{ camion.patente }}
              </option>
            </select>
          </label>

          <!-- CHOFER -->

          <label>
            Chofer

            <select v-model="pedido.chofer" required>
              <option disabled :value="null">Elegí un chofer</option>

              <option
                v-for="chofer in choferes"
                :key="chofer.id"
                :value="chofer"
              >
                {{ chofer.nombre }}
                {{ chofer.apellido }}
                · {{ chofer.documento }}
              </option>
            </select>
          </label>

          <!-- PRODUCTO -->

          <label>
            Producto

            <select v-model="pedido.producto" required>
              <option disabled :value="null">Elegí un producto</option>

              <option
                v-for="producto in productos"
                :key="producto.id"
                :value="producto"
              >
                {{ producto.nombre }}
              </option>
            </select>
          </label>
        </div>

        <!-- ==================================
             DATOS FALTANTES
        =================================== -->

        <p v-if="!camiones.length">
          Para cargar un camión, entrá en

          <RouterLink :to="{ name: 'Camiones' }"> Camiones </RouterLink>.
        </p>

        <p v-if="!choferes.length">
          Para cargar un chofer, entrá en

          <RouterLink :to="{ name: 'Choferes' }"> Choferes </RouterLink>.
        </p>

        <p v-if="!productos.length">
          Para cargar un producto, entrá en

          <RouterLink :to="{ name: 'Productos' }"> Productos </RouterLink>.
        </p>

        <!-- ==================================
             TARJETAS DINÁMICAS
        =================================== -->

        <div v-if="pedido.camion || pedido.producto" class="flota-resumen">
          <!-- CISTERNAS -->

          <div v-if="pedido.camion" class="flota-tarjeta">
            <strong> Cisternas de {{ pedido.camion.patente }} </strong>

            <ul v-if="cisternasCamion.length">
              <li v-for="cisterna in cisternasCamion" :key="cisterna.id">
                {{ cisterna.codigoExterno }}

                ·

                {{
                  cisterna.capacidad == null
                    ? "Sin capacidad"
                    : litros.format(cisterna.capacidad) + " L"
                }}
              </li>
            </ul>

            <p v-else>Sin cisternas registradas.</p>
          </div>

          <!-- TEMPERATURA -->

          <div v-if="pedido.producto" class="flota-tarjeta">
            <strong>
              {{ pedido.producto.nombre }}
            </strong>

            <p>Umbral de temperatura</p>

            <p>
              {{
                pedido.producto.umbralTemperatura == null
                  ? "Sin configurar"
                  : pedido.producto.umbralTemperatura + " °C"
              }}
            </p>

            <!-- DENSIDAD DE REFERENCIA -->

            <p v-if="pedido.producto.densidadReferenciaKgL > 0">
              Densidad de referencia ·

              {{
                formatoDensidad.format(pedido.producto.densidadReferenciaKgL)
              }}

              kg/L
            </p>

            <p v-else>Sin densidad de referencia</p>

            <!-- VOLUMEN ESTIMADO -->

            <p v-if="volumenEstimado != null">
              Volumen estimado ·

              <strong> {{ litros.format(volumenEstimado) }} L </strong>
            </p>
          </div>
        </div>
      </fieldset>

      <!-- ==================================
           ERRORES
      =================================== -->

      <p v-if="errorAlta" class="flota-error" role="alert">
        {{ errorAlta }}
      </p>

      <!-- ==================================
           GUARDAR
      =================================== -->

      <div class="flota-acciones">
        <button
          type="submit"
          class="accion-principal"
          :disabled="
            enviando ||
            creada ||
            !pedido.camion ||
            !pedido.chofer ||
            !pedido.producto
          "
        >
          {{ enviando ? "Guardando…" : "Crear orden" }}
        </button>
      </div>
    </form>
  </main>
</template>

<style scoped src="../assets/flota.css"></style>

<style scoped>
/* ========================================
   CONTENEDOR PRINCIPAL
======================================== */

.pagina-orden {
  min-height: 100vh;
  align-content: start;
  background: var(--campo-flota);
  padding: 1rem max(1rem, calc((100% - 66rem) / 2));
}

/* ========================================
   MODO OSCURO
======================================== */

html[data-tema="oscuro"] .pagina-orden {
  color-scheme: dark;
}

/* ========================================
   TÍTULOS
======================================== */

h3 {
  margin-top: 0.65rem;
  font-weight: 700;
}

/* ========================================
   SELECTORES
======================================== */

select {
  width: 100%;
  min-width: 0;
  padding: 0.6rem 0.7rem;
  font: inherit;

  color: var(--texto-flota);
  background: var(--campo-flota);

  border: 1px solid var(--borde-flota);
  border-radius: 0.45rem;
}

/* ========================================
   LISTADO DE CISTERNAS
======================================== */

ul {
  list-style: none;
  padding: 0;
}

/* ========================================
   RESPONSIVE
======================================== */

@media (max-width: 560px) {
  .flota-resumen {
    grid-template-columns: 1fr;
  }
}
</style>
