package com.tpfinal.iw3.correo;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.tpfinal.iw3.eventos.AlarmaAbierta;

import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Service
public class CorreoAlarmas {

    private final CorreoRepository repo;

    private final JavaMailSender smtp;

    // ========================================
    // CONFIGURACIÓN SMTP
    // ========================================

    @Value("${spring.mail.host}")
    private String servidor;

    @Value("${iw3.alarmas.correo.remitente}")
    private String remitente;

    @Value("${iw3.alarmas.correo.destinatarios:}")
    private String iniciales;

    // ========================================
    // CONSTRUCTOR
    // ========================================

    public CorreoAlarmas(
            CorreoRepository repo,
            JavaMailSender smtp) {

        this.repo = repo;
        this.smtp = smtp;
    }

    // ========================================
    // DTO DE CONFIGURACIÓN
    // ========================================

    public record Ajustes(

        String servidor,

        String destinatarios

    ) {}

    // ========================================
    // CONSULTAR CONFIGURACIÓN
    // ========================================

    public Ajustes consultar() {

        String texto = repo.findById(servidor)

                .map(
                    ConfiguracionCorreo::getDestinatarios
                )

                .orElse(iniciales);

        return new Ajustes(
            servidor,
            texto
        );
    }

    // ========================================
    // VALIDAR DIRECCIONES
    // ========================================

    private List<String> validar(String texto) {

        Map<String, String> unicos =
                new LinkedHashMap<>();

        for (
            String parte :
            Objects.toString(texto, "")
                .split("[,;\\r\\n]+")
        ) {

            String correo = parte.strip();

            if (correo.isEmpty()) {
                continue;
            }

            try {

                InternetAddress destino =
                        new InternetAddress(
                            correo,
                            true
                        );

                destino.validate();

                if (

                    destino.isGroup()

                    || !correo.equals(
                        destino.getAddress()
                    )

                    || correo.length() > 254

                    || correo.chars()
                        .anyMatch(Character::isISOControl)

                ) {

                    throw new AddressException();

                }

            } catch (AddressException e) {

                throw new IllegalArgumentException(
                    "Revisá las direcciones. "
                    + "Usá solo correos, sin nombres."
                );
            }

            // Evitar destinatarios duplicados

            unicos.putIfAbsent(

                correo.toLowerCase(Locale.ROOT),

                correo

            );
        }

        if (unicos.isEmpty()) {

            throw new IllegalArgumentException(
                "Ingresá al menos un correo."
            );
        }

        return List.copyOf(
            unicos.values()
        );
    }

    // ========================================
    // GUARDAR CONFIGURACIÓN
    // ========================================

    public Ajustes guardar(String texto) {

        String lista = String.join(
            "\n",
            validar(texto)
        );

        ConfiguracionCorreo config =
                new ConfiguracionCorreo();

        config.setServidor(servidor);

        config.setDestinatarios(lista);

        repo.saveAndFlush(config);

        return new Ajustes(
            servidor,
            lista
        );
    }

    // ========================================
    // ESCUCHAR EVENTO DE ALARMA
    // ========================================

    @Async
    @TransactionalEventListener
    public void enviar(AlarmaAbierta alarma) {

        try {

            // Recuperar destinatarios

            var destinos = validar(

                consultar().destinatarios()

            );

            // Crear mensaje

            SimpleMailMessage mensaje =
                    new SimpleMailMessage();

            // Remitente

            mensaje.setFrom(remitente);

            // Destinatarios en copia oculta

            mensaje.setBcc(

                destinos.toArray(String[]::new)

            );

            // Asunto

            mensaje.setSubject(

                "Tankers | Alarma de temperatura | Orden #"

                + alarma.numeroOrden()

            );

            // Cuerpo del correo

            mensaje.setText("""

                    Orden #%s

                    Temperatura registrada: %s °C

                    Umbral aplicado: %s °C

                    Fecha de detección: %s

                    Ingresá a Tankers para revisar la alarma.

                    """.formatted(

                        alarma.numeroOrden(),

                        alarma.temperatura(),

                        alarma.umbral(),

                        alarma.fecha()

                    )
            );

            // Enviar correo

            smtp.send(mensaje);

            log.info(

                "SMTP aceptó la alarma de la orden {}",

                alarma.ordenId()

            );

        } catch (Exception e) {

            log.error(

                "No se pudo enviar la alarma de la orden {} ({})",

                alarma.ordenId(),

                e.getClass().getSimpleName()

            );
        }
    }
}