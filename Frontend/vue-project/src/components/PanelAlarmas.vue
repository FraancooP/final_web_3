<script setup>
import { computed, onMounted, onUnmounted, ref } from "vue";
import { toast } from "vue-sonner";
import { observarTablero } from "@/services/medicionesSocket";
import { crearSincronizacion } from "@/services/sincronizacion";
import authService from "@/services/authService";
import {
  aceptarAlarma,
  listarAlarmasPendientes,
} from "@/services/alarmaService";

const pendientes = ref([]);
const observaciones = ref({});
const enviando = ref(null);
const errorLectura = ref(false);
const primeraLecturaLista = ref(false);
const esAdmin = computed(() => authService.getCurrentUser()?.rol === "ADMIN");

let dejarDeObservar;
let activo = false;
let revision = 0;
const sonidoActivo = ref(false);
let contextoAudio = null;

async function alternarSonido() {
  if (sonidoActivo.value) {
    sonidoActivo.value = false;
    return;
  }

  try {
    if (!contextoAudio) {
      contextoAudio = new AudioContext();
    }

    await contextoAudio.resume();
    sonidoActivo.value = contextoAudio.state === "running";

    if (sonidoActivo.value) {
      reproducirAviso(); // Tono de prueba al activar
    }
  } catch {
    sonidoActivo.value = false;
    toast.error("El navegador no pudo activar el sonido");
  }
}

function reproducirAviso() {
  if (!sonidoActivo.value || contextoAudio?.state !== "running") return;

  const inicio = contextoAudio.currentTime;

  for (const [indice, frecuencia] of [660, 880].entries()) {
    const oscilador = contextoAudio.createOscillator();
    const volumen = contextoAudio.createGain();
    const desde = inicio + indice * 0.17;
    const hasta = desde + 0.12;

    oscilador.type = "sine";
    oscilador.frequency.value = frecuencia;
    volumen.gain.setValueAtTime(0, desde);
    volumen.gain.linearRampToValueAtTime(0.1, desde + 0.015);
    volumen.gain.linearRampToValueAtTime(0, hasta);

    oscilador.connect(volumen);
    volumen.connect(contextoAudio.destination);
    oscilador.onended = () => {
      oscilador.disconnect();
      volumen.disconnect();
    };

    oscilador.start(desde);
    oscilador.stop(hasta);
  }
}

const sincronizacion = crearSincronizacion(async signal => {
  const revisionInicial = revision;
  const nuevas = await listarAlarmasPendientes({ signal, timeout: 10000 });
  if (signal.aborted || revisionInicial !== revision) return;

  const anteriores = new Set(pendientes.value.map((alarma) => alarma.id));
  const incorporadas = nuevas.filter((alarma) => !anteriores.has(alarma.id));

  if (primeraLecturaLista.value && incorporadas.length > 0) {
    reproducirAviso();

    const alarma = incorporadas[0];
    const titulo =
      incorporadas.length === 1
        ? `Temperatura alta · Orden ${alarma.numeroOrden}`
        : `${incorporadas.length} alarmas de temperatura nuevas`;

    toast.warning(titulo, {
      description: `Orden ${alarma.numeroOrden}: ${alarma.temperaturaRegistrada} °C · Umbral ${alarma.umbralAplicado} °C`,
      position: "top-left",
    });
  }

  pendientes.value = nuevas;
  primeraLecturaLista.value = true;
  errorLectura.value = false;
}, () => { errorLectura.value = true; });

async function aceptar(alarma) {
  if (enviando.value !== null) return;
  enviando.value = alarma.id;

  try {
    await aceptarAlarma(alarma.id, observaciones.value[alarma.id]);
    if (!activo) return;

    quitarDelPanel(alarma.id);
    toast.success(`Alarma aceptada · Orden ${alarma.numeroOrden}`);
  } catch (error) {
    if (!activo) return;

    const estado = error.response?.status;
    if (estado === 409 || estado === 404) {
      quitarDelPanel(alarma.id);
      toast.info("La alarma ya no está pendiente");
    } else if (estado === 403) {
      toast.error("Tu cuenta no tiene permiso para aceptar alarmas");
    } else {
      toast.error("No se pudo confirmar la aceptación");
    }
  } finally {
    enviando.value = null;
  }
}

function quitarDelPanel(id) {
  revision++;
  pendientes.value = pendientes.value.filter((alarma) => alarma.id !== id);
  delete observaciones.value[id];
  sincronizacion.actualizar();
}

onMounted(() => {
  activo = true;
  dejarDeObservar = observarTablero({
    sincronizar: sincronizacion.actualizar,
    cambio(evento) {
      if (evento.tipo === "ALARMAS") sincronizacion.actualizar();
    }
  });
  sincronizacion.actualizar();
});

onUnmounted(() => {
  activo = false;
  dejarDeObservar?.();
  sincronizacion.cancelar();

  if (contextoAudio && contextoAudio.state !== "closed") {
    void contextoAudio.close();
  }
});

// ========================================
// COMPARTIR ALARMAS CON EL DASHBOARD
// ========================================

const numerosPendientes = computed(() => {

  if (
    !primeraLecturaLista.value ||
    errorLectura.value
  ) {
    return null
  }

  return new Set(
    pendientes.value.map(
      alarma => String(alarma.numeroOrden)
    )
  )

})

defineExpose({
  numerosPendientes
})
</script>

<template>
  <div class="control-sonido">
    <button
      type="button"
      class="boton-sonido"
      :aria-pressed="sonidoActivo"
      @click="alternarSonido"
    >
      Sonido de alarmas: {{ sonidoActivo ? "activado" : "silenciado" }}
    </button>
  </div>
  <section v-if="pendientes.length || errorLectura" class="panel-alarmas">
    <p v-if="errorLectura" role="status" class="aviso-conexion">
      No se pudieron actualizar las alarmas. Reintentando…
    </p>

    <details v-if="pendientes.length">
      <summary>
        Alarmas de temperatura pendientes ({{ pendientes.length }})
      </summary>

      <article v-for="alarma in pendientes" :key="alarma.id" class="alarma">
        <strong>Orden {{ alarma.numeroOrden }}</strong>
        <p>
          Temperatura registrada <b>{{ alarma.temperaturaRegistrada }} °C</b> ·
          Umbral {{ alarma.umbralAplicado }} °C
        </p>
        <small>{{
          new Date(alarma.fechaDeteccion).toLocaleString("es-AR")
        }}</small>

        <form v-if="esAdmin" @submit.prevent="aceptar(alarma)">
          <label :for="`observacion-${alarma.id}`"
            >Observación (opcional)</label
          >
          <input
            :id="`observacion-${alarma.id}`"
            v-model="observaciones[alarma.id]"
            maxlength="500"
          />
          <button type="submit" :disabled="enviando !== null">
            {{ enviando === alarma.id ? "Guardando…" : "Aceptar alarma" }}
          </button>
        </form>
      </article>
    </details>
  </section>
</template>

<style scoped>
.panel-alarmas {
  margin-block: 0.75rem;
  padding: 0.8rem 1rem;
  border: 1px solid #b45309;
  border-inline-start: 4px solid #f59e0b;
  border-radius: 0.65rem;
  color: inherit;
}
summary {
  cursor: pointer;
  font-weight: 700;
}
.alarma {
  margin-top: 0.8rem;
  padding-top: 0.8rem;
  border-top: 1px solid #a1620755;
}
.alarma p,
.aviso-conexion {
  margin: 0.3rem 0;
}
form {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  align-items: center;
  margin-top: 0.6rem;
}
input {
  background: transparent;
  color: inherit;
  border: 1px solid #94a3b8;
  border-radius: 0.4rem;
  padding: 0.4rem;
}
button {
  background: #92400e;
  color: white;
  border: 0;
  border-radius: 0.4rem;
  padding: 0.5rem 0.8rem;
  cursor: pointer;
}
button:disabled {
  opacity: 0.6;
  cursor: wait;
}
.control-sonido {
  display: flex;
  justify-content: flex-end;
  margin-block: .5rem;
}

.boton-sonido {
  background: transparent;
  color: inherit;
  border: 1px solid #64748b;
  border-radius: .5rem;
  padding: .4rem .75rem;
  font: inherit;
  font-size: .85rem;
  cursor: pointer;
}

.boton-sonido[aria-pressed="true"] {
  border-color: #0891b2;
  box-shadow: inset 0 0 0 1px #0891b2;
}
</style>
