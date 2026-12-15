package com.tpfinal.iw3.model.dto;

import com.tpfinal.iw3.model.Cliente;

public record ClienteResponseDTO(

    Long id,
    String codigoExterno,
    String razonSocial,
    String contacto

) {

    public static ClienteResponseDTO desdeEntidad(
            Cliente cliente) {

        return new ClienteResponseDTO(

            cliente.getId(),
            cliente.getCodigoExterno(),
            cliente.getRazonSocial(),
            cliente.getContacto()

        );
    }
}