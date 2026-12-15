package com.tpfinal.iw3.model.dto;

import java.time.LocalDateTime;

import com.tpfinal.iw3.model.AlarmaTemperatura;

/**
 * Representa una alarma de temperatura asociada
 * a una orden de carga.
 *
 * Permite consultar tanto alarmas pendientes
 * como alarmas aceptadas.
 */
public record AlarmaHistorialDTO(

        Long id,

        Long ordenId,

        Integer numeroOrden,

        Double temperatura,

        Double umbral,

        LocalDateTime deteccion,

        LocalDateTime fechaAceptacion,

        String usuario,

        String observacion,

        String estado

) {

    public static AlarmaHistorialDTO desdeEntidad(
            AlarmaTemperatura alarma) {

        return new AlarmaHistorialDTO(

                alarma.getId(),

                alarma.getOrden().getId(),

                alarma.getOrden().getNumeroOrden(),

                alarma.getTemperaturaRegistrada(),

                alarma.getUmbralAplicado(),

                alarma.getFechaDeteccion(),

                alarma.getFechaAceptacion(),

                alarma.getAceptadaPor() != null
                        ? alarma.getAceptadaPor().getUsername()
                        : null,

                alarma.getObservacion(),

                alarma.getFechaAceptacion() == null
                        ? "PENDIENTE"
                        : "ACEPTADA"

        );
    }
}