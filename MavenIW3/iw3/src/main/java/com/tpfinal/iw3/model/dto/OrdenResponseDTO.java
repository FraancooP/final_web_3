package com.tpfinal.iw3.model.dto;

import java.time.LocalDateTime;

import com.tpfinal.iw3.model.Orden;
import com.tpfinal.iw3.model.EstadoOrden;

public record OrdenResponseDTO(

    // Identificación
    Long id,
    Integer numeroOrden,
    String codigoExterno,

    // Estado
    EstadoOrden estado,

    // Información general
    CamionDTO camion,
    String chofer,
    String cliente,
    String producto,

    // Pesajes
    Double tara,
    Double pesajeFinal,

    // Objetivo de carga
    Integer presetKg,

    // Mediciones actuales
    Double ultimaMasaAcomulada,
    Double ultimaTemperatura,
    Double ultimaDensidad,
    Double ultimoCaudal,

    // Fechas
    LocalDateTime fechaRecepcionInicial,
    LocalDateTime fechaPesajeInicial,
    LocalDateTime fechaInicioCarga,
    LocalDateTime fechaFinCarga,
    LocalDateTime fechaPesajeFinal,
    LocalDateTime ultimaActualizacion

) {

    // Información resumida del camión

    public record CamionDTO(
        Long id,
        String patente,
        String descripcion
    ) {}

    // Conversión de entidad a DTO

    public static OrdenResponseDTO desdeEntidad(Orden orden) {

        CamionDTO camionDTO = null;

        if (orden.getCamion() != null) {

            camionDTO = new CamionDTO(
                orden.getCamion().getId(),
                orden.getCamion().getPatente(),
                orden.getCamion().getDescripcion()
            );
        }

        String chofer = null;

        if (orden.getChofer() != null) {

            chofer = orden.getChofer().getNombre()
                    + " "
                    + orden.getChofer().getApellido();
        }

        String cliente = orden.getCliente() != null
                ? orden.getCliente().getRazonSocial()
                : null;

        String producto = orden.getProducto() != null
                ? orden.getProducto().getNombre()
                : null;

        return new OrdenResponseDTO(

            orden.getId(),
            orden.getNumeroOrden(),
            orden.getCodigoExterno(),

            orden.getEstado(),

            camionDTO,
            chofer,
            cliente,
            producto,

            orden.getTara(),
            orden.getPesajeFinal(),

            orden.getPresetKg(),

            orden.getUltimaMasaAcomulada(),
            orden.getUltimaTemperatura(),
            orden.getUltimaDensidad(),
            orden.getUltimoCaudal(),

            orden.getFechaRecepcionInicial(),
            orden.getFechaPesajeInicial(),
            orden.getFechaInicioCarga(),
            orden.getFechaFinCarga(),
            orden.getFechaPesajeFinal(),
            orden.getUltimaActualizacion()
        );
    }
}