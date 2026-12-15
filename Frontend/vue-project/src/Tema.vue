<script setup>
import { ref } from 'vue'

const oscuro = ref(
  document.documentElement.dataset.tema === 'oscuro'
)

function cambiarTema() {
  oscuro.value = !oscuro.value

  const tema = oscuro.value ? 'oscuro' : 'claro'

  document.documentElement.dataset.tema = tema

  localStorage.setItem('tankers.tema', tema)
}
</script>

<template>
  <button
    type="button"
    class="tema"
    @click="cambiarTema"
    :aria-label="oscuro ? 'Activar modo claro' : 'Activar modo oscuro'"
  >
    <span aria-hidden="true">
      {{ oscuro ? '☀' : '☾' }}
    </span>

    {{ oscuro ? 'Claro' : 'Oscuro' }}
  </button>
</template>