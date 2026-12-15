package com.tpfinal.iw3.model.dto;

import com.tpfinal.iw3.model.DetalleOrden;

public record DetalleOrdenResponseDTO(

    Long id,

    Long estampaTiempo,

    float masaAcumulada,

    float temperatura,

    float densidad,

    float caudal

) {

    public static DetalleOrdenResponseDTO desdeEntidad(
            DetalleOrden detalle) {

        return new DetalleOrdenResponseDTO(

            detalle.getId(),

            detalle.getEstampaTiempo(),

            detalle.getMasaAcomulada(),

            detalle.getTemperatura(),

            detalle.getDensidad(),

            detalle.getCaudal()
        );
    }
}