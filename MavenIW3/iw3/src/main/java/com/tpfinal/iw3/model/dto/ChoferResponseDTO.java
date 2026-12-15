package com.tpfinal.iw3.model.dto;

import com.tpfinal.iw3.model.Chofer;

/**
 * DTO de respuesta para los choferes.
 *
 * Contiene los datos necesarios para la visualización
 * y creación de órdenes de carga.
 */
public record ChoferResponseDTO(

    Long id,
    String codigoExterno,
    String nombre,
    String apellido,
    String documento

) {

    /**
     * Convierte una entidad Chofer en su DTO de respuesta.
     */
    public static ChoferResponseDTO desdeEntidad(
            Chofer chofer) {

        return new ChoferResponseDTO(

            chofer.getId(),
            chofer.getCodigoExterno(),
            chofer.getNombre(),
            chofer.getApellido(),
            chofer.getDocumento()

        );
    }
}