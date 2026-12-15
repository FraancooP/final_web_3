package com.tpfinal.iw3.auditoria;

import com.tpfinal.iw3.model.EstadoOrden;
import com.tpfinal.iw3.model.Orden;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class AuditoriaOrden {

    private final CambioEstadoRepository cambios;

    public AuditoriaOrden(
            CambioEstadoRepository cambios) {

        this.cambios = cambios;
    }

    // ========================================
    // REGISTRAR CREACIÓN DE ORDEN
    // ========================================

    public void registrarAlta(Orden orden) {

        if (orden.getId() == null
                || orden.getEstado()
                    != EstadoOrden.PENDIENTE_PESAJE_INICIAL) {

            throw new IllegalStateException(
                "Alta de orden inválida"
            );
        }

        guardar(
            orden,
            null,
            "CLI1",
            "Orden recibida"
        );
    }

    // ========================================
    // AVANZAR ESTADO DE UNA ORDEN
    // ========================================

    public void avanzar(
            Orden orden,
            EstadoOrden destino,
            String proceso,
            String observacion) {

        EstadoOrden anterior = orden.getEstado();

        // Validar transición permitida

        if (anterior == null
                || destino == null
                || !anterior.puedeTransicionarA(destino)) {

            throw new IllegalStateException(
                "Transición inválida de "
                + anterior
                + " a "
                + destino
            );
        }

        // Actualizar estado

        orden.setEstado(destino);

        // Registrar auditoría

        guardar(
            orden,
            anterior,
            proceso,
            observacion
        );
    }

    // ========================================
    // GUARDAR REGISTRO DE AUDITORÍA
    // ========================================

    private void guardar(
            Orden orden,
            EstadoOrden anterior,
            String proceso,
            String observacion) {

        var auth = SecurityContextHolder
                .getContext()
                .getAuthentication();

        String usuario =
                auth != null
                && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken)

                ? auth.getName()
                : null;

        cambios.save(
            new CambioEstado(
                orden,
                anterior,
                usuario,
                proceso,
                observacion
            )
        );
    }
}