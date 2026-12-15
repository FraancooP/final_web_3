<script setup>
import { ref, computed, watch, onUnmounted, inject } from "vue";
import HistorialEstados from "@/components/HistorialEstados.vue";
import { useRoute } from "vue-router";

// ========================================
// COMPONENTES
// ========================================

import AlarmasOrden from "@/components/AlarmasOrden.vue";

import ConciliacionOrden from "@/components/ConciliacionOrden.vue";

import HistorialMediciones from "@/components/HistorialMediciones.vue";

// ========================================
// SERVICIOS
// ========================================

import servicio from "@/services/ordenService";

import { estadoSocket, observarTablero } from "@/services/medicionesSocket";

import { aplicarMedicion, unirHistorial } from "@/services/historialMediciones";

import { crearSincronizacion } from "@/services/sincronizacion";

// ========================================
// PANEL GLOBAL DE ALARMAS
// ========================================

const ubicarPanelAlarmas = inject("ubicarPanelAlarmas");

// ========================================
// VARIABLES REACTIVAS
// ========================================

const ruta = useRoute();

const orden = ref(null);

const datos = ref([]);

const error = ref("");

const lectura = ref("");

const ahora = ref(Date.now());

// ========================================
// RELOJ INTERNO
// ========================================

// Actualiza el tiempo transcurrido.
// No genera consultas al backend.

const reloj = setInterval(() => {
  ahora.value = Date.now();
}, 1000);

onUnmounted(() => {
  clearInterval(reloj);
});

// ========================================
// RECUPERACIÓN DE INFORMACIÓN
// Y SUSCRIPCIÓN WEBSOCKET
// ========================================

watch(
  () => ruta.params.id,

  (id, previo, limpiar) => {
    if (id == null) return;

    orden.value = null;

    datos.value = [];

    error.value = "";

    lectura.value = "";

    let recibidas = null;

    // Registrar hora de última lectura

    function marcarLectura() {
      lectura.value = new Date().toLocaleTimeString("es-AR");
    }

    // ====================================
    // SINCRONIZACIÓN CON EL BACKEND
    // ====================================

    const sincronizacion = crearSincronizacion(
      async (signal) => {
        const config = {
          signal,
          timeout: 10000,
        };

        recibidas = [];

        try {
          // Recuperar cabecera de la orden

          const { data } = await servicio.getOrdenById(id, config);

          if (signal.aborted) return;

          if (String(data?.id) !== String(id)) {
            throw new Error("Orden incorrecta");
          }

          orden.value = data;

          // Incorporar mediciones recibidas
          // mientras se consultaba la orden

          for (const m of recibidas) {
            aplicarMedicion(orden.value, m);
          }

          // Recuperar historial almacenado

          const respuesta = await servicio.getHistorial(id, config);

          if (signal.aborted) return;

          if (!Array.isArray(respuesta.data)) {
            throw new Error("Historial inválido");
          }

          // Unificar historial REST y WebSocket
          // evitando registros duplicados

          datos.value = unirHistorial(respuesta.data, recibidas);

          marcarLectura();

          error.value = "";
        } catch (e) {
          if (e.response?.status === 404 && !signal.aborted) {
            error.value = "No se encontró la orden o su historial.";

            return;
          }

          throw e;
        } finally {
          recibidas = null;
        }
      },

      () => {
        error.value = "No se pudo sincronizar la orden. Reintentando…";
      },
    );

    // ====================================
    // ESCUCHAR EVENTOS WEBSOCKET
    // ====================================

    const dejarDeObservar = observarTablero({
      sincronizar: sincronizacion.actualizar,

      // Cambios de estado de la orden

      cambio(cambio) {
        if (
          cambio.tipo === "ORDENES" &&
          (cambio.ordenId == null || String(cambio.ordenId) === String(id))
        ) {
          sincronizacion.actualizar();
        }
      },

      // Recepción de nuevas mediciones

      medicion(m) {
        // Ignorar mediciones de otras órdenes

        if (String(m.ordenId) !== String(id)) {
          return;
        }

        // Conservar mediciones durante
        // una sincronización REST

        recibidas?.push(m);

        // Actualizar historial y gráficos

        datos.value = unirHistorial(datos.value, [m]);

        // Actualizar valores de cabecera

        aplicarMedicion(orden.value, m);

        marcarLectura();
      },
    });

    // Primera consulta al ingresar

    sincronizacion.actualizar();

    // ====================================
    // LIMPIEZA DE SUSCRIPCIONES
    // ====================================

    limpiar(() => {
      dejarDeObservar();

      sincronizacion.cancelar();
    });
  },

  {
    immediate: true,
  },
);

// ========================================
// ESTADO DE CARGA
// ========================================

const activa = computed(
  () =>
    orden.value?.estado === "CON_PESAJE_INICIAL" &&
    !!orden.value.fechaInicioCarga,
);

// ========================================
// MASA ACUMULADA
// ========================================

const masa = computed(() => orden.value?.ultimaMasaAcomulada);

// ========================================
// PORCENTAJE DE CARGA
// ========================================

const porcentaje = computed(() =>
  masa.value != null && orden.value?.presetKg > 0
    ? (masa.value * 100) / orden.value.presetKg
    : null,
);

// ========================================
// NIVEL VISUAL DE LA CISTERNA
// ========================================

// Limitar únicamente la representación
// gráfica entre 0 y 100%.

const nivel = computed(() => Math.min(100, Math.max(0, porcentaje.value ?? 0)));

// Mostrar el porcentaje real aunque
// exista un exceso sobre el preset.

const textoPorcentaje = computed(() =>
  porcentaje.value == null ? "—" : porcentaje.value.toFixed(1) + "%",
);

// ========================================
// CONVERTIR SEGUNDOS A HH:MM:SS
// ========================================

function duracion(seg) {
  if (!Number.isFinite(seg) || seg < 0) {
    return "—";
  }

  return [
    Math.floor(seg / 3600),

    Math.floor(seg / 60) % 60,

    Math.floor(seg) % 60,
  ]

    .map((n) => String(n).padStart(2, "0"))

    .join(":");
}

// ========================================
// TIEMPO TRANSCURRIDO
// ========================================

const tiempo = computed(() =>
  activa.value
    ? duracion((ahora.value - Date.parse(orden.value.fechaInicioCarga)) / 1000)
    : "—",
);

// ========================================
// ETA - TIEMPO ESTIMADO RESTANTE
// ========================================

// Fórmula:
//
// Masa restante = Preset - Masa acumulada
//
// ETA (segundos) =
// Masa restante / Caudal * 3600

const eta = computed(() => {
  const o = orden.value;

  if (!activa.value || porcentaje.value == null || !(o.ultimoCaudal > 0)) {
    return "—";
  }

  return duracion(
    Math.ceil((Math.max(0, o.presetKg - masa.value) * 3600) / o.ultimoCaudal),
  );
});

// ========================================
// FORMATO NUMÉRICO
// ========================================

const num = (v) =>
  v == null
    ? "—"
    : v.toLocaleString("es-AR", {
        maximumFractionDigits: 3,
      });
</script>

<template>
  <section class="p-4 md:p-6 min-h-screen bg-gray-50">
    <!-- ==================================
         VOLVER AL DASHBOARD
    =================================== -->

    <RouterLink :to="{ name: 'Ordenes' }" class="text-blue-600">
      ← Volver a órdenes
    </RouterLink>

    <!-- ==================================
         PANEL GLOBAL DE ALARMAS
    =================================== -->

    <div :ref="ubicarPanelAlarmas"></div>

    <!-- ==================================
         CONTROL DE ERRORES
    =================================== -->

    <p
      v-if="error"
      role="alert"
      class="my-4 p-3 rounded-lg bg-red-50 text-red-700"
    >
      {{ error }}
    </p>

    <!-- ==================================
         CARGA INICIAL
    =================================== -->

    <p v-if="!orden && !error" class="py-6">Consultando la orden…</p>

    <template v-if="orden">
      <!-- ==================================
           INFORMACIÓN GENERAL
      =================================== -->

      <h1 class="mt-5 text-2xl font-bold">Orden #{{ orden.numeroOrden }}</h1>

      <p class="text-gray-600 mb-5">
        {{ activa ? "En carga" : orden.estado?.replaceAll("_", " ") }}

        · {{ orden.camion?.patente }}

        · {{ orden.chofer }}

        · {{ orden.cliente }}

        · {{ orden.producto }}
      </p>

      <div class="grid md:grid-cols-2 gap-4">
        <!-- ==================================
             PANEL DE LA CISTERNA
        =================================== -->

        <article class="bg-white border border-gray-200 rounded-xl p-5">
          <b>
            {{ num(masa) }}

            /

            {{ num(orden.presetKg) }} kg
          </b>

          <!-- ================================
               CAMIÓN CISTERNA SVG
          ================================= -->

          <svg
            viewBox="0 0 360 120"
            class="w-full max-w-sm mx-auto"
            role="img"
            aria-label="Progreso de la cisterna"
          >
            <!-- Forma interior del tanque -->

            <defs>
              <clipPath id="tanque">
                <rect x="12" y="9" width="238" height="72" rx="34" />
              </clipPath>
            </defs>

            <!-- Tanque vacío -->

            <rect x="12" y="9" width="238" height="72" rx="34" fill="#19324b" />

            <!-- Combustible animado -->

            <g clip-path="url(#tanque)">
              <rect
                x="12"
                width="238"
                height="72"
                fill="#087f94"
                class="nivel"
                :y="81 - 0.72 * nivel"
              />
            </g>

            <!-- Porcentaje de llenado -->

            <text
              x="131"
              y="52"
              fill="white"
              font-size="21"
              text-anchor="middle"
            >
              {{ textoPorcentaje }}
            </text>

            <!-- Cabina del camión -->

            <path d="M258 88V24H307L342 60V88Z" fill="#168cbb" />

            <!-- Ventana -->

            <path d="M278 34H302L325 59H278Z" fill="#c5f3ff" />

            <!-- Chasis -->

            <path d="M16 87H345" stroke="#64748b" stroke-width="8" />

            <!-- Ruedas -->

            <circle
              v-for="x in [52, 92, 225, 312]"
              :key="x"
              :cx="x"
              cy="97"
              r="13"
              stroke="#334155"
              stroke-width="8"
              fill="#b8ccdf"
            />
          </svg>

          <!-- ================================
               TIEMPOS DE CARGA
          ================================= -->

          <p>
            Transcurrido {{ tiempo }}

            · ETA {{ eta }}
          </p>
        </article>

        <!-- ==================================
             MÉTRICAS ACTUALES
        =================================== -->

        <article class="bg-white border border-gray-200 rounded-xl p-5">
          <h2 class="font-bold mb-3">Últimas mediciones</h2>

          <div class="flex items-center flex-wrap gap-5">
            <!-- ================================
                 INDICADOR CIRCULAR
            ================================= -->

            <svg
              viewBox="0 0 120 120"
              width="132"
              height="132"
              role="img"
              aria-label="Porcentaje de la meta"
            >
              <!-- Fondo del indicador -->

              <circle
                cx="60"
                cy="60"
                r="51"
                fill="none"
                stroke="#8296b3"
                stroke-opacity=".22"
                stroke-width="9"
              />

              <!-- Progreso dinámico -->

              <circle
                cx="60"
                cy="60"
                r="51"
                fill="none"
                pathLength="100"
                stroke-width="9"
                :stroke="porcentaje > 100 ? '#f97316' : '#14b8a6'"
                stroke-dasharray="100 100"
                transform="rotate(-90 60 60)"
                :stroke-dashoffset="100 - nivel"
                style="transition: stroke-dashoffset 0.7s"
              />

              <!-- Porcentaje -->

              <text
                x="60"
                y="62"
                text-anchor="middle"
                fill="currentColor"
                font-size="20"
                font-weight="700"
              >
                {{ textoPorcentaje }}
              </text>

              <text
                x="60"
                y="80"
                text-anchor="middle"
                fill="currentColor"
                font-size="10"
              >
                DE LA META
              </text>
            </svg>

            <!-- ================================
                 INDICADORES NUMÉRICOS
            ================================= -->

            <dl class="grid gap-2 tabular-nums">
              <div
                v-for="[nombre, valor, unidad] in [
                  ['Temperatura', orden.ultimaTemperatura, '°C'],

                  ['Densidad', orden.ultimaDensidad, 'kg/m³'],

                  ['Caudal', orden.ultimoCaudal, 'kg/h'],
                ]"
                :key="nombre"
              >
                <dt class="text-gray-600 text-xs">
                  {{ nombre }}
                </dt>

                <dd>
                  <b class="text-xl">
                    {{ num(valor) }}
                  </b>

                  {{ unidad }}
                </dd>
              </div>
            </dl>
          </div>

          <!-- ================================
               ESTADO DE CONEXIÓN
          ================================= -->

          <p class="text-gray-600 mt-3 text-sm">
            {{ estadoSocket }}

            · Última lectura

            {{ lectura || "—" }}
          </p>
        </article>
      </div>
      <!-- ========================================
     AUDITORÍA DE ESTADOS
========================================= -->

      <HistorialEstados
        :key="'estados-' + orden.id + '-' + orden.estado"
        :orden-id="orden.id"
      />
      <!-- ==================================
           ALARMAS INDIVIDUALES DE LA ORDEN
      =================================== -->

      <AlarmasOrden :key="'alarmas-' + orden.id" :orden-id="orden.id" />

      <!-- ==================================
           HISTORIAL DE MEDICIONES
      =================================== -->

      <p v-if="!lectura && !datos.length">
        {{ error ? "Historial no disponible." : "Consultando historial…" }}
      </p>

      <p v-else-if="!datos.length">Todavía no hay mediciones registradas.</p>

      <!-- ==================================
           TABLA PAGINADA Y GRÁFICOS
      =================================== -->

      <HistorialMediciones
        v-else
        :key="'historial-' + orden.id"
        :datos="datos"
      />

      <!-- ==================================
           CONCILIACIÓN Y REPORTE PDF
      =================================== -->

      <ConciliacionOrden
        v-if="orden.estado === 'FINALIZADA' && orden.id != null"
        :key="'conciliacion-' + orden.id"
        :orden-id="orden.id"
      />
    </template>
  </section>
</template>

<style scoped>
/* ========================================
   ANIMACIÓN DE LLENADO DE LA CISTERNA
======================================== */

.nivel {
  transition: y 0.8s ease;
}
</style>
