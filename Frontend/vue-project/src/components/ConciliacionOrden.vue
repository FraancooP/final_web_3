<script setup>
import { computed, onMounted, ref } from 'vue'
import ordenService from '@/services/ordenService'

const props = defineProps({
  ordenId: { type: Number, required: true }
})

const informe = ref(null)
const cargando = ref(false)
const error = ref('')
const exportando = ref(false)
const errorPdf = ref('')

const formato = new Intl.NumberFormat('es-AR', {
  maximumFractionDigits: 3
})

function medida(valor, unidad = '') {
  if (valor == null) return 'Sin dato'
  return `${formato.format(valor)}${unidad ? ' ' + unidad : ''}`
}

const filas = computed(() => {
  const c = informe.value
  if (!c) return []

  return [
    ['Preset de la orden', medida(c.presetKg, 'kg')],
    ['Pesaje inicial (tara)', medida(c.pesajeInicial, 'kg')],
    ['Pesaje final', medida(c.pesajeFinal, 'kg')],
    ['Neto por balanza', medida(c.netoPorBalanza, 'kg')],
    ['Masa registrada por el caudalímetro', medida(c.productoCargado, 'kg')],
    ['Diferencia (balanza menos caudalímetro)', medida(c.diferencia, 'kg')],
    ['Diferencia porcentual', medida(c.porcentajeDiferencia, '%')],
    ['Temperatura promedio', medida(c.promedioTemperatura, '°C')],
    ['Densidad promedio', medida(c.promedioDensidad, 'kg/m³')],
    ['Caudal promedio', medida(c.promedioCaudal, 'kg/h')],
    ['Mediciones registradas', medida(c.cantidadDetalles)]
  ]
})

async function cargar() {
  cargando.value = true
  error.value = ''

  try {
    const respuesta = await ordenService.getConciliacion(props.ordenId)
    informe.value = respuesta.data ?? respuesta
  } catch (e) {
    const estado = e.response?.status

    if (estado === 409) {
      error.value = 'La orden todavía no está finalizada.'
    } else if (estado === 422) {
      error.value = 'Faltan datos para calcular la conciliación.'
    } else {
      error.value = 'No se pudo cargar la conciliación.'
    }
  } finally {
    cargando.value = false
  }
}

async function descargarPdf() {
  if (!informe.value || exportando.value) return
  exportando.value = true
  errorPdf.value = ''

  try {
    const { jsPDF } = await import('jspdf')
    const doc = new jsPDF()
    const numero = informe.value.numeroOrden

    doc.setFont('helvetica', 'bold')
    doc.setFontSize(20)
    doc.text('Tankers', 20, 25)

    doc.setFontSize(15)
    doc.text(`Conciliación de la orden ${numero}`, 20, 39)

    doc.setFont('helvetica', 'normal')
    doc.setFontSize(10)
    doc.text(`Estado: finalizada  |  Emitido: ${new Date().toLocaleString('es-AR')}`, 20, 49)
    doc.setDrawColor(160)
    doc.line(20, 55, 190, 55)

    let y = 67
    for (const [etiqueta, valor] of filas.value) {
      doc.text(etiqueta, 20, y)
      doc.text(valor, 190, y, { align: 'right' })
      y += 11
    }

    doc.save(`Tankers-conciliacion-orden-${numero}.pdf`)
  } catch {
    errorPdf.value = 'No se pudo generar el PDF. Podés volver a intentarlo.'
  } finally {
    exportando.value = false
  }
}

onMounted(cargar)
</script>

<template>
  <section class="conciliacion" aria-label="Conciliación de carga">
    <header>
      <h2>Conciliación de carga</h2>
      <button
        v-if="informe"
        type="button"
        :disabled="exportando"
        @click="descargarPdf"
      >
        {{ exportando ? 'Generando…' : 'Descargar PDF' }}
      </button>
    </header>

    <p v-if="cargando" role="status">Cargando conciliación…</p>

    <div v-else-if="error" role="alert">
      <p>{{ error }}</p>
      <button type="button" @click="cargar">Reintentar</button>
    </div>

    <dl v-else-if="informe">
      <div v-for="[etiqueta, valor] in filas" :key="etiqueta">
        <dt>{{ etiqueta }}</dt>
        <dd>{{ valor }}</dd>
      </div>
    </dl>

    <p v-if="errorPdf" role="alert">{{ errorPdf }}</p>
  </section>
</template>

<style scoped>
.conciliacion {
  margin-block: 1rem;
  padding: 1rem 1.25rem;
  border: 1px solid #64748b66;
  border-radius: .85rem;
  color: inherit;
}
header, dl > div {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: .5rem 1rem;
}
h2 { margin: 0; font-size: 1.15rem; }
dl { margin: 1rem 0 0; }
dl > div { padding: .55rem 0; border-top: 1px solid #64748b44; }
dd { margin: 0; font-weight: 650; font-variant-numeric: tabular-nums; }
button {
  padding: .45rem .8rem;
  border: 1px solid #0891b2;
  border-radius: .45rem;
  background: transparent;
  color: inherit;
  cursor: pointer;
}
button:disabled { opacity: .6; cursor: wait; }
</style>