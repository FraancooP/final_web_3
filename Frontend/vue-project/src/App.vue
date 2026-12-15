<script setup>
import { onUnmounted, provide, shallowRef, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Toaster, toast } from 'vue-sonner'
import 'vue-sonner/style.css'
import PanelAlarmas from '@/components/PanelAlarmas.vue'
import { cerrarSocket, estadoSocket, iniciarSocket } from '@/services/medicionesSocket'

const ruta = useRoute()
const panel = shallowRef(null)

provide('panelAlarmas', panel)
const lugarPanel = shallowRef(null)
provide('ubicarPanelAlarmas', nodo => { lugarPanel.value = nodo })

watch(() => Boolean(ruta.meta.requiresAuth), autenticada => {
  if (autenticada) iniciarSocket()
  else cerrarSocket()
}, { immediate: true })

watch(estadoSocket, (estado, anterior) => {
  if (estado === 'Reconectando' && anterior === 'En vivo') {
    toast.warning('Se cortó la conexión en vivo. Reconectando…')
  } else if (estado === 'En vivo' && anterior === 'Reconectando') {
    toast.success('Conexión recuperada. Actualizando el tablero.')
  }
})

onUnmounted(cerrarSocket)
</script>

<template>
  <Toaster position="top-left" rich-colors close-button />
  <router-view />
  <Teleport v-if="ruta.meta.requiresAuth" :to="lugarPanel || 'body'">
    <PanelAlarmas ref="panel" />
  </Teleport>
</template>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
}
</style>
