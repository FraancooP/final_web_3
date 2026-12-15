import { createApp } from 'vue'
import App from './App.vue'
import router from './router'

import BotonTema from './Tema.vue'
import './tema.css'

// Recuperar el tema guardado
document.documentElement.dataset.tema =
  localStorage.getItem('tankers.tema') || 'oscuro'

// Inicializar aplicación
createApp(App)
  .component('BotonTema', BotonTema)
  .use(router)
  .mount('#app')