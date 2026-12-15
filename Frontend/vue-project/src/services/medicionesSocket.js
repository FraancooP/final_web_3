import { shallowRef } from "vue";
import { Client } from "@stomp/stompjs";
import api from "./api";
import authService from "./authService";

export const estadoSocket = shallowRef("Desconectado");
const observadores = new Set();
let cliente = null;

export function observarTablero(funciones) {
  observadores.add(funciones);
  return () => observadores.delete(funciones);
}

function avisar(evento, datos) {
  for (const observador of observadores) observador[evento]?.(datos);
}

export function iniciarSocket() {
  if (cliente || !authService.getToken()) return;
  const url = new URL(api.defaults.baseURL, window.location.origin);
  url.protocol = url.protocol === "https:" ? "wss:" : "ws:";
  url.pathname = "/ws";
  url.search = "";
  url.hash = "";

  const conexion = new Client({
    brokerURL: url.href,
    reconnectDelay: 3000,
    connectionTimeout: 8000,
    beforeConnect() {
      if (cliente !== conexion) return;
      const token = authService.getToken();
      if (!token) {
        cerrarSocket();
        return;
      }
      conexion.connectHeaders = { Authorization: "Bearer " + token };
    },
    onConnect() {
      if (cliente !== conexion) return;
      const recibir = (tipo) => (mensaje) => {
        if (cliente === conexion) avisar(tipo, JSON.parse(mensaje.body));
      };
      conexion.subscribe("/topic/mediciones", recibir("medicion"));
      conexion.subscribe("/topic/cambios", recibir("cambio"));
      // Spring procesa estas suscripciones en orden. Al recibir la confirmación
      // ya podemos recuperar por REST los cambios ocurridos durante el corte.
      conexion.subscribe("/app/listo", () => {
        if (cliente !== conexion) return;
        estadoSocket.value = "En vivo";
        avisar("sincronizar");
      });
    },
    onWebSocketClose(evento) {
      if (cliente !== conexion) {
        return;
      }

      // Cuenta modificada por el administrador

      if (evento.code === 1008) {
        cerrarSocket();

        authService.logout();

        window.location.replace("/");

        return;
      }

      // Desconexión temporal del servidor

      estadoSocket.value = "Reconectando";
    },
    onStompError() {
      if (cliente === conexion) estadoSocket.value = "Conexión rechazada";
    },
  });
  cliente = conexion;
  estadoSocket.value = "Conectando";
  conexion.activate();
}

export function cerrarSocket() {
  const anterior = cliente;
  cliente = null;
  estadoSocket.value = "Desconectado";
  if (anterior) void anterior.deactivate({ force: true });
}
