package com.tpfinal.iw3.model.dto;

public record ProductoRequestDTO(

    String codigoExterno,

    String nombre,

    String descripcion,

    Double umbralTemperatura,

    Double densidadReferenciaKgL

) {}