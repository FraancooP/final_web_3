package com.tpfinal.iw3.eventos;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.tpfinal.iw3.security.WebSocketConfig;

@Component
public class MedicionWebSocketListener {

    private final SimpMessagingTemplate mensajeria;

    public MedicionWebSocketListener(SimpMessagingTemplate mensajeria) {
        this.mensajeria = mensajeria;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void enviar(MedicionRegistrada medicion) {
        mensajeria.convertAndSend(WebSocketConfig.TOPIC_MEDICIONES, medicion);
    }
}