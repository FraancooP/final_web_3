package com.tpfinal.iw3.model.dto;

import com.tpfinal.iw3.model.Cisterna;

public record CisternaResponseDTO(

    Long id,
    String codigoExterno,
    String nombre,
    Integer capacidad,
    String patente

) {

    public static CisternaResponseDTO desdeEntidad(
            Cisterna cisterna) {

        return new CisternaResponseDTO(

            cisterna.getId(),
            cisterna.getCodigoExterno(),
            cisterna.getNombre(),
            cisterna.getCapacidad(),

            cisterna.getCamion() != null
                ? cisterna.getCamion().getPatente()
                : null

        );
    }
}