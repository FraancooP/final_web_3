package com.tpfinal.iw3.model.dto;

import com.tpfinal.iw3.model.Producto;

public record ProductoResponseDTO(

    Long id,

    String codigoExterno,

    String nombre,

    String descripcion,

    Double umbralTemperatura,

    Double densidadReferenciaKgL

) {

    public static ProductoResponseDTO desdeEntidad(
            Producto producto) {

        return new ProductoResponseDTO(

            producto.getId(),

            producto.getCodigoExterno(),

            producto.getNombre(),

            producto.getDescripcion(),

            producto.getUmbralTemperatura(),

            producto.getDensidadReferenciaKgL()

        );
    }
}