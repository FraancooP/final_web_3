package com.tpfinal.iw3.eventos;

import java.util.Map;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.annotation.SubscribeMapping;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Controller
public class CambiosTablero implements WebMvcConfigurer {

    private final SimpMessagingTemplate mensajes;

    public CambiosTablero(SimpMessagingTemplate mensajes) {
        this.mensajes = mensajes;
    }

    public record Cambio(String tipo, Long ordenId) {}

    // Respuesta dirigida únicamente a la sesión que acaba de suscribirse.
    @SubscribeMapping("/listo")
    public Map<String, Boolean> listo() {
        return Map.of("listo", true);
    }

    @TransactionalEventListener
    public void alarmaAbierta(AlarmaAbierta evento) {
        notificar("ALARMAS", evento.ordenId());
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Estos comandos REST terminan después del commit del servicio.
        // La medición ya tiene su propio evento AFTER_COMMIT en CLI3.
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                        Object handler, Exception error) {
                if (error != null || !"POST".equals(request.getMethod())
                        || response.getStatus() < 200 || response.getStatus() >= 300) {
                    return;
                }
                String patron = String.valueOf(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
                notificar(patron.startsWith("/api/v1/alarmas/") ? "ALARMAS" : "ORDENES", null);
            }
        }).addPathPatterns(
                "/api/v1/integration/cli1/ordenes/externa",
                "/api/v1/integration/cli2/ordenes/pesaje-inicial",
                "/api/v1/integration/cli2/ordenes/pesaje-final",
                "/api/v1/integration/cli3/ordenes/close",
                "/api/v1/alarmas/*/aceptacion");
    }

    private void notificar(String tipo, Long ordenId) {
        mensajes.convertAndSend("/topic/cambios", new Cambio(tipo, ordenId));
    }
}
