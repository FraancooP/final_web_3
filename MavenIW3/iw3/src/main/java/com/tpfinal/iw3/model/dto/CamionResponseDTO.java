package com.tpfinal.iw3.model.dto;

import com.tpfinal.iw3.model.Camion;

public record CamionResponseDTO(

    Long id,
    String codigoExterno,
    String patente,
    String descripcion

) {

    public static CamionResponseDTO desdeEntidad(
            Camion camion) {

        return new CamionResponseDTO(

            camion.getId(),
            camion.getCodigoExterno(),
            camion.getPatente(),
            camion.getDescripcion()

        );
    }
}