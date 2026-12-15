package com.tpfinal.iw3.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import com.tpfinal.iw3.auth.filters.JWTAuthorizationFilter;
import com.tpfinal.iw3.auth.model.persistence.UserRepository;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.transaction.event.TransactionalEventListener;

import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

import org.springframework.web.socket.handler.WebSocketHandlerDecorator;

import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;

import com.tpfinal.iw3.auth.controller.UsuarioRestController.CuentaEditada;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    public static final String TOPIC_MEDICIONES = "/topic/mediciones";

    private final UserRepository userRepository;
    private final String origen;

    public WebSocketConfig(
            UserRepository userRepository,
            @Value("${iw3.websocket.origen:http://localhost:5174}") String origen) {
        this.userRepository = userRepository;
        this.origen = origen;
    }
    // ========================================
    // SESIONES WEBSOCKET ACTIVAS
    // ========================================

    private final ConcurrentHashMap<String, WebSocketSession> sesiones = new ConcurrentHashMap<>();

    @Override
    public void configureWebSocketTransport(
            WebSocketTransportRegistration registro) {

        registro.addDecoratorFactory(

                handler -> new WebSocketHandlerDecorator(handler) {

                    @Override
                    public void afterConnectionEstablished(
                            WebSocketSession sesion)
                            throws Exception {

                        sesiones.put(
                                sesion.getId(),
                                sesion);

                        super.afterConnectionEstablished(
                                sesion);

                    }

                    @Override
                    public void afterConnectionClosed(
                            WebSocketSession sesion,
                            CloseStatus estado)
                            throws Exception {

                        sesiones.remove(
                                sesion.getId());

                        super.afterConnectionClosed(
                                sesion,
                                estado);

                    }

                }

        );

    }

    // ========================================
    // CERRAR SESIONES DE CUENTAS MODIFICADAS
    // ========================================

    @TransactionalEventListener
    public void cerrarSesiones(CuentaEditada evento) {

        for (WebSocketSession sesion : sesiones.values()) {

            if (evento.id().equals(
                    sesion.getAttributes().get("cuentaId"))) {

                try {

                    sesion.close(

                            CloseStatus.POLICY_VIOLATION
                                    .withReason("Cuenta actualizada")

                    );

                } catch (IOException ex) {

                    org.slf4j.LoggerFactory
                            .getLogger(WebSocketConfig.class)
                            .warn(
                                    "Error cerrando sesión de cuenta {}",
                                    evento.id(),
                                    ex);

                }

            }

        }

    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.setPreserveReceiveOrder(true);
        registry.addEndpoint("/ws").setAllowedOrigins(origen);
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.setApplicationDestinationPrefixes("/app");
        registry.enableSimpleBroker("/topic");
        registry.setPreservePublishOrder(true);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> mensaje, MessageChannel canal) {
                StompHeaderAccessor headers = MessageHeaderAccessor.getAccessor(
                        mensaje, StompHeaderAccessor.class);

                if (headers == null) {
                    return mensaje;
                }

                StompCommand comando = headers.getCommand();

                if (comando == StompCommand.CONNECT || comando == StompCommand.STOMP) {
                    String bearer = headers.getFirstNativeHeader("Authorization");

                    if (bearer == null || !bearer.startsWith("Bearer ")) {
                        throw new AccessDeniedException("Falta el token de acceso");
                    }

                    var usuario = JWTAuthorizationFilter.autenticarToken(
                            bearer.substring(7), userRepository);

                    if (usuario == null) {
                        throw new AccessDeniedException("Token inválido o vencido");
                    }

                    // Verificar que sea una cuenta interna

                    boolean interno = usuario.getAuthorities()
                            .stream()
                            .anyMatch(a ->

                            "ROLE_ADMIN".equals(a.getAuthority())

                                    ||

                                    "ROLE_OPERADOR".equals(a.getAuthority())

                            );

                    if (!interno ||
                            headers.getSessionAttributes() == null) {

                        throw new AccessDeniedException(
                                "Se requiere una cuenta interna");

                    }

                    // Asociar el usuario con su sesión WebSocket

                    var cuenta = (com.tpfinal.iw3.auth.model.User) usuario.getPrincipal();

                    headers.getSessionAttributes().put(
                            "cuentaId",
                            cuenta.getIdUser());

                    headers.setUser(usuario);
                }

                if (comando == StompCommand.SUBSCRIBE
                        && (headers.getUser() == null
                                || !(TOPIC_MEDICIONES.equals(headers.getDestination())
                                        || "/topic/cambios".equals(headers.getDestination())
                                        || "/app/listo".equals(headers.getDestination())))) {
                    throw new AccessDeniedException("Suscripción no autorizada");
                }

                if (comando == StompCommand.SEND) {
                    throw new AccessDeniedException(
                            "Las mediciones se registran mediante la API de carga");
                }

                return mensaje;
            }
        });
    }
}