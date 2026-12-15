<script setup>
import { inject } from "vue";
import { estadoSocket } from "@/services/medicionesSocket";
import { ref, computed, onUnmounted } from "vue";

import { useRoute, useRouter } from "vue-router";

import {
  Mail,
  Fuel,
  PanelLeft,
  ClipboardList,
  Truck,
  Users,
  Cylinder,
  Package,
  Bell,
  LogOut,
} from "lucide-vue-next";

import { toast } from "vue-sonner";

import auth from "@/services/authService";
import api from "@/services/api";

// ========================================
// USUARIO Y NAVEGACIÓN
// ========================================

const ubicarPanelAlarmas = inject("ubicarPanelAlarmas");
const route = useRoute();
const router = useRouter();

const usuario = auth.getCurrentUser();

// Recuperar la preferencia del menú

const compacto = ref(localStorage.getItem("tankers.menu") === "mini");

// ========================================
// RELOJ EN TIEMPO REAL
// ========================================

const ahora = ref(new Date());

const reloj = setInterval(() => {
  ahora.value = new Date();
}, 1000);

// ========================================
// OPCIONES DEL MENÚ
// ========================================

// ========================================
// OPCIONES DEL MENÚ
// ========================================

const menu = [
  ["Ordenes", "Órdenes", ClipboardList],

  ["Camiones", "Camiones", Truck],

  ["Choferes", "Choferes", Users],

  ["Cisternas", "Cisternas", Cylinder],

  ["Productos", "Productos", Package],
];

// ========================================
// OPCIONES EXCLUSIVAS DEL ADMINISTRADOR
// ========================================

if (usuario?.rol === "ADMIN") {
  menu.push(["Usuarios", "Usuarios", Users]);

  menu.push(["Correos", "Correos de alarma", Mail]);
}

// Obtener título de la sección actual

const titulo = computed(() => menu.find((m) => m[0] === route.name)?.[1]);

// ========================================
// CONTRAER O EXPANDIR MENÚ
// ========================================

function alternar() {
  compacto.value = !compacto.value;

  localStorage.setItem("tankers.menu", compacto.value ? "mini" : "normal");
}

// ========================================
// CERRAR SESIÓN
// ========================================

function salir() {
  auth.logout();

  router.replace({
    name: "Login",
  });
}

// ========================================
// ESTADO DE CONEXIÓN
// ========================================

const estado = ref("Sin consultas");
const avisos = ref([]);

// ========================================
// REGISTRAR CAMBIOS DE CONEXIÓN
// ========================================

function registrar(texto) {
  // Evitar repetir notificaciones
  if (estado.value === texto) return;

  const anterior = estado.value;

  estado.value = texto;

  // Evitar notificar la primera conexión
  if (texto === "API OK" && anterior === "Sin consultas") return;

  const mensaje = texto === "API OK" ? "La API volvió a responder" : texto;

  avisos.value.unshift(
    new Date().toLocaleTimeString("es-AR") + " · " + mensaje,
  );

  // Conservar los últimos cinco avisos
  avisos.value = avisos.value.slice(0, 5);

  if (texto === "API OK") {
    toast.success(mensaje);
  } else {
    toast.error(mensaje);
  }
}

// ========================================
// INTERCEPTOR DE CONEXIÓN
// ========================================

const interceptor = api.interceptors.response.use(
  (respuesta) => {
    registrar("API OK");

    return respuesta;
  },

  (err) => {
    // Ignorar solicitudes canceladas

    if (err.code === "ERR_CANCELED") {
      return Promise.reject(err);
    }

    // El servidor respondió, incluso si
    // rechazó la operación solicitada

    if (err.response) {
      registrar("API OK");
    }

    // No se recibió respuesta del servidor
    else if (err.request) {
      registrar("Sin respuesta");
    }

    // Propagar el error al componente
    // que realizó la solicitud

    return Promise.reject(err);
  },
);

// ========================================
// LIMPIEZA DEL COMPONENTE
// ========================================

onUnmounted(() => {
  clearInterval(reloj);

  api.interceptors.response.eject(interceptor);
});
</script>

<template>
  <!-- ====================================
       ESTRUCTURA PRINCIPAL
  ===================================== -->

  <div class="panel min-h-screen bg-gray-50" :class="{ mini: compacto }">
    <!-- ==================================
         MENÚ LATERAL
    =================================== -->

    <aside class="sidebar">
      <!-- LOGOTIPO -->

      <div class="marca">
        <div class="logo-icon">
          <Fuel :size="24" />
        </div>

        <span>TANKERS</span>
      </div>

      <!-- SEPARADOR -->

      <div class="separador"></div>

      <!-- TÍTULO DE NAVEGACIÓN -->

      <div class="menu-titulo">
        <span>GESTIÓN</span>
      </div>

      <!-- NAVEGACIÓN -->

      <nav aria-label="Secciones">
        <RouterLink
          v-for="[nombre, texto, icono] in menu"
          :key="nombre"
          :to="{ name: nombre }"
          :title="texto"
          :aria-label="texto"
        >
          <component :is="icono" :size="19" />

          <span>{{ texto }}</span>
        </RouterLink>
      </nav>

      <!-- SECCIÓN INFERIOR -->

      <div class="separador"></div>

      <!-- INFORMACIÓN DEL USUARIO -->

      <div class="usuario-lateral">
        <div class="avatar-lateral">
          {{ usuario?.username?.[0]?.toUpperCase() || "?" }}
        </div>

        <div class="usuario-datos">
          <span class="usuario-nombre">
            {{ usuario?.username }}
          </span>

          <span class="usuario-email">
            {{ usuario?.email }}
          </span>
        </div>
      </div>

      <!-- CERRAR SESIÓN -->

      <button
        class="salir"
        @click="salir"
        title="Cerrar sesión"
        aria-label="Cerrar sesión"
      >
        <LogOut :size="19" />

        <span>Cerrar sesión</span>
      </button>
    </aside>

    <!-- ==================================
         CONTENIDO PRINCIPAL
    =================================== -->

    <div class="contenido">
      <!-- ==================================
           BARRA SUPERIOR
      =================================== -->

      <header class="barra-superior bg-white border-b border-gray-200">
        <!-- BOTÓN DEL MENÚ -->

        <button
          class="plegar"
          @click="alternar"
          :aria-expanded="!compacto"
          aria-label="Alternar menú"
          title="Expandir o contraer menú"
        >
          <PanelLeft :size="21" />
        </button>

        <!-- TÍTULO DE LA SECCIÓN -->

        <div class="titulo-seccion">
          <h2>
            {{ titulo }}
          </h2>
        </div>

        <!-- ESTADO DEL BACKEND -->

        <div
          class="estado"
          :class="{
            ok: estadoSocket === 'En vivo' && estado !== 'Sin respuesta',
            fallo:
              estadoSocket === 'Reconectando' || estado === 'Sin respuesta',
          }"
        >
          {{ estado === "Sin respuesta" ? "API sin respuesta" : estadoSocket }}
        </div>

        <!-- SEPARADOR VERTICAL -->

        <div class="separador-vertical"></div>

        <!-- FECHA Y HORA -->

        <div class="reloj">
          <span class="hora">
            {{
              ahora.toLocaleTimeString("es-AR", {
                hour12: false,
              })
            }}
          </span>

          <span class="fecha text-gray-600">
            {{ ahora.toLocaleDateString("es-AR") }}
          </span>
        </div>

        <!-- CAMBIO DE TEMA -->

        <BotonTema />

        <!-- ==================================
             NOTIFICACIONES
        =================================== -->

        <details class="notificaciones">
          <summary aria-label="Avisos de conexión" title="Notificaciones">
            <Bell :size="20" />

            <span v-if="avisos.length" class="contador">
              {{ avisos.length }}
            </span>
          </summary>

          <div class="avisos bg-white border border-gray-200">
            <div class="avisos-header">
              <b>Notificaciones</b>

              <button v-if="avisos.length" class="limpiar" @click="avisos = []">
                Limpiar
              </button>
            </div>

            <p v-if="!avisos.length" class="sin-avisos text-gray-500">
              Sin avisos en esta sesión
            </p>

            <div v-for="(a, i) in avisos" :key="i" class="aviso-item">
              {{ a }}
            </div>
          </div>
        </details>

        <!-- AVATAR DEL USUARIO -->

        <strong class="avatar" :title="usuario?.username">
          {{ usuario?.username?.[0]?.toUpperCase() || "?" }}
        </strong>
      </header>

      <!-- ==================================
           VISTAS DINÁMICAS
      =================================== -->

      <main class="contenido-vista">
        <div :ref="ubicarPanelAlarmas"></div>
        <RouterView />
      </main>
    </div>
  </div>
</template>

<style scoped>
/* ========================================
   ESTRUCTURA PRINCIPAL
======================================== */

.panel {
  display: grid;

  grid-template-columns: 216px minmax(0, 1fr);

  grid-template-areas: "sidebar contenido";

  width: 100%;

  min-height: 100vh;

  transition: grid-template-columns 0.25s ease;
}

/* MENÚ CONTRAÍDO */

.panel.mini {
  grid-template-columns: 72px minmax(0, 1fr);
}

/* ========================================
   MENÚ LATERAL
======================================== */

.sidebar {
  grid-area: sidebar;

  position: sticky;
  top: 0;

  height: 100dvh;

  min-width: 0;

  display: flex;
  flex-direction: column;

  background: linear-gradient(165deg, #102741 0%, #0b1b30 40%, #081322 100%);

  color: #b9cce0;

  padding: 0 10px 14px;

  border-right: 1px solid #20364e;

  overflow: hidden;
}

/* ========================================
   LOGOTIPO
======================================== */

.marca {
  display: flex;
  align-items: center;

  gap: 12px;

  height: 76px;

  padding: 0 10px;

  flex-shrink: 0;

  letter-spacing: 3px;

  font-size: 17px;
  font-weight: 800;

  color: #65e4f6;

  white-space: nowrap;
  overflow: hidden;
}

.logo-icon {
  display: flex;
  align-items: center;
  justify-content: center;

  width: 34px;
  height: 34px;

  flex-shrink: 0;

  border-radius: 10px;

  background: rgba(34, 211, 238, 0.1);

  color: #67e8f9;

  box-shadow: 0 0 15px rgba(34, 211, 238, 0.1);
}

/* ========================================
   SEPARADORES
======================================== */

.separador {
  height: 1px;

  background: rgba(148, 163, 184, 0.16);

  margin: 0 8px;

  flex-shrink: 0;
}

.separador-vertical {
  height: 24px;
  width: 1px;

  background: rgba(148, 163, 184, 0.3);
}

/* ========================================
   TÍTULO DEL MENÚ
======================================== */

.menu-titulo {
  padding: 22px 14px 10px;

  color: #7089a7;

  font-size: 10px;
  font-weight: 700;

  letter-spacing: 2px;
}

/* ========================================
   NAVEGACIÓN
======================================== */

.sidebar nav {
  flex: 1;

  overflow-y: auto;
  overflow-x: hidden;
}

.sidebar nav a,
.salir {
  display: flex;
  align-items: center;

  gap: 13px;

  padding: 14px;

  font-size: 14px;
  font-weight: 500;

  border-radius: 10px;

  margin: 5px 0;

  white-space: nowrap;

  overflow: hidden;

  transition:
    background 0.2s ease,
    color 0.2s ease;
}

.sidebar :deep(svg) {
  flex-shrink: 0;
}

.sidebar nav a:hover {
  background: rgba(255, 255, 255, 0.07);

  color: white;
}

/* ========================================
   SECCIÓN ACTIVA
======================================== */

.sidebar nav a.router-link-active {
  background: linear-gradient(
    90deg,
    rgba(6, 182, 212, 0.23),
    rgba(6, 182, 212, 0.08)
  );

  color: #75edff;

  box-shadow: inset 3px 0 #44d4ec;
}

/* ========================================
   USUARIO DEL MENÚ LATERAL
======================================== */

.usuario-lateral {
  display: flex;
  align-items: center;

  gap: 10px;

  padding: 16px 8px;

  overflow: hidden;
}

.avatar-lateral {
  display: grid;
  place-items: center;

  width: 36px;
  height: 36px;

  flex-shrink: 0;

  border-radius: 12px;

  background: #164570;

  color: #a6f3ff;

  font-weight: 700;
}

.usuario-datos {
  display: flex;
  flex-direction: column;

  min-width: 0;

  gap: 3px;
}

.usuario-nombre {
  font-size: 13px;
  font-weight: 600;

  color: #e2e8f0;
}

.usuario-email {
  font-size: 11px;

  color: #8ca3bd;

  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* ========================================
   CERRAR SESIÓN
======================================== */

.salir {
  color: #ffadb5;

  cursor: pointer;

  width: 100%;
}

.salir:hover {
  background: rgba(239, 68, 68, 0.12);

  color: #fca5a5;
}

/* ========================================
   MENÚ CONTRAÍDO
======================================== */

.mini .sidebar span,
.mini .usuario-datos {
  display: none;
}

.mini .menu-titulo {
  padding: 10px 0;
}

.mini .marca,
.mini .usuario-lateral,
.mini .sidebar nav a,
.mini .salir {
  justify-content: center;

  padding-left: 0;
  padding-right: 0;
}

/* ========================================
   CONTENIDO PRINCIPAL
======================================== */

.contenido {
  grid-area: contenido;

  min-width: 0;

  width: 100%;

  display: flex;
  flex-direction: column;
}

.contenido-vista {
  flex: 1;

  min-width: 0;

  width: 100%;

  padding: 24px;

  overflow-x: auto;
}

/* ========================================
   BARRA SUPERIOR
======================================== */

.barra-superior {
  display: flex;
  align-items: center;

  gap: 18px;

  padding: 12px 24px;

  min-height: 72px;

  position: sticky;
  top: 0;

  z-index: 20;

  flex-wrap: wrap;
}

.titulo-seccion {
  margin-right: auto;
}

.titulo-seccion h2 {
  font-size: 17px;
  font-weight: 650;
}

.plegar {
  display: grid;
  place-items: center;

  width: 36px;
  height: 36px;

  border-radius: 9px;

  cursor: pointer;

  transition: 0.2s;
}

.plegar:hover {
  background: rgba(56, 189, 248, 0.15);
}

/* ========================================
   AVATAR SUPERIOR
======================================== */

.avatar {
  display: grid;
  place-items: center;

  width: 36px;
  height: 36px;

  border-radius: 50%;

  background: linear-gradient(135deg, #164570, #036b98);

  color: #dbfaff;

  font-size: 15px;

  cursor: default;
}

/* ========================================
   RELOJ
======================================== */

.reloj {
  display: flex;
  flex-direction: column;

  align-items: center;

  gap: 2px;

  font-variant-numeric: tabular-nums;
}

.hora {
  font-size: 14px;
  font-weight: 600;
}

.fecha {
  font-size: 11px;
}

/* ========================================
   ESTADO DE CONEXIÓN
======================================== */

.estado {
  display: flex;
  align-items: center;

  gap: 8px;

  font-size: 12px;
  font-weight: 500;

  white-space: nowrap;

  padding: 7px 12px;

  border-radius: 20px;

  background: rgba(148, 163, 184, 0.1);
}

.estado::before {
  content: "";

  width: 8px;
  height: 8px;

  border-radius: 50%;

  background: #94a3b8;
}

.estado.ok {
  background: rgba(16, 185, 129, 0.12);

  color: #047857;
}

.estado.ok::before {
  background: #10b981;

  box-shadow: 0 0 8px rgba(16, 185, 129, 0.6);
}

.estado.fallo {
  background: rgba(239, 68, 68, 0.12);

  color: #b91c1c;
}

.estado.fallo::before {
  background: #f05264;

  box-shadow: 0 0 8px rgba(240, 82, 100, 0.6);
}

/* ========================================
   NOTIFICACIONES
======================================== */

.notificaciones {
  position: relative;
}

.notificaciones summary {
  display: grid;
  place-items: center;

  position: relative;

  width: 36px;
  height: 36px;

  border-radius: 9px;

  cursor: pointer;

  list-style: none;
}

.notificaciones summary:hover {
  background: rgba(56, 189, 248, 0.15);
}

.notificaciones summary::-webkit-details-marker {
  display: none;
}

.contador {
  position: absolute;

  top: -3px;
  right: -3px;

  display: grid;
  place-items: center;

  width: 17px;
  height: 17px;

  background: #ef4444;

  color: white;

  border-radius: 50%;

  font-size: 10px;
  font-weight: bold;
}

.avisos {
  position: absolute;

  right: 0;
  top: 46px;

  width: min(310px, 70vw);

  z-index: 50;

  font-size: 13px;

  padding: 16px;

  border-radius: 14px;

  box-shadow: 0 15px 40px rgba(0, 0, 0, 0.25);
}

.avisos-header {
  display: flex;
  align-items: center;
  justify-content: space-between;

  margin-bottom: 14px;
}

.limpiar {
  color: #0284c7;

  font-size: 12px;

  cursor: pointer;
}

.sin-avisos {
  text-align: center;

  padding: 18px 0;

  font-size: 13px;
}

.aviso-item {
  padding: 12px 0;

  border-top: 1px solid rgba(148, 163, 184, 0.2);
}

/* ========================================
   ADAPTACIÓN AL MODO OSCURO
======================================== */

:global(html[data-tema="oscuro"]) .estado.ok {
  color: #6ee7b7;
}

:global(html[data-tema="oscuro"]) .estado.fallo {
  color: #fda4af;
}

:global(html[data-tema="oscuro"]) .limpiar {
  color: #5ee1f5;
}

/* ========================================
   DISEÑO RESPONSIVE
======================================== */

@media (max-width: 1100px) {
  .barra-superior {
    gap: 12px;
    padding: 12px 16px;
  }

  .contenido-vista {
    padding: 16px;
  }
}

@media (max-width: 900px) {
  .panel,
  .panel.mini {
    grid-template-columns: 64px minmax(0, 1fr);
  }

  .sidebar {
    padding-inline: 6px;
  }

  .sidebar span,
  .usuario-datos,
  .plegar,
  .reloj,
  .separador-vertical {
    display: none;
  }

  .sidebar .marca,
  .sidebar .usuario-lateral,
  .sidebar nav a,
  .sidebar .salir {
    justify-content: center;

    padding-left: 0;
    padding-right: 0;
  }

  .menu-titulo {
    padding: 8px 0;
  }

  .barra-superior {
    gap: 10px;
    padding: 10px;
  }

  .contenido-vista {
    padding: 12px;
  }
}

@media (max-width: 600px) {
  .titulo-seccion h2 {
    font-size: 14px;
  }

  .estado {
    order: 5;
    width: 100%;
  }

  .avatar {
    display: none;
  }
}

@media (prefers-reduced-motion: reduce) {
  .panel,
  .sidebar nav a,
  .salir {
    transition: none;
  }
}
</style>
