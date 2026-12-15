package com.tpfinal.iw3.integration.cli3.controllers;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonAlias;

import com.tpfinal.iw3.integration.cli3.model.business.interfaces.IOrdenCli3Business;

import com.tpfinal.iw3.model.DetalleOrden;
import com.tpfinal.iw3.model.Orden;

import com.tpfinal.iw3.model.business.excepciones.BusinessException;
import com.tpfinal.iw3.model.business.excepciones.ConflictException;
import com.tpfinal.iw3.model.business.excepciones.NotFoundException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/integration/cli3/ordenes")
@Tag(name = "CLI3 - Carga")
public class OrdenCli3RestController {

    private final IOrdenCli3Business negocio;

    public OrdenCli3RestController(
            IOrdenCli3Business negocio) {

        this.negocio = negocio;
    }

    // ========================================
    // DTO DE RESPUESTA DE ACTIVACIÓN
    // ========================================

    public record Activacion(

        Long id,

        String codigoExterno,

        Integer preset

    ) {}

    // ========================================
    // DTO DE ENTRADA DE MEDICIONES
    // ========================================

    public record Medicion(

        @JsonAlias("masaAcumulada")
        Float masaAcomulada,

        Float densidad,

        Float temperatura,

        Float caudal

    ) {}

    // ========================================
    // VALIDAR FORMATO DE CONTRASEÑA
    // ========================================

    private Integer clave(String valor) {

        if (!valor.matches("[1-9][0-9]{4}")) {

            throw new IllegalArgumentException(
                "La clave debe tener cinco dígitos"
            );
        }

        return Integer.valueOf(valor);
    }

    // ========================================
    // PUNTO 3 - ACTIVACIÓN DE CARGA
    // ========================================

    @PostMapping("/validate")

    @Operation(
        summary = "Validar número externo y contraseña para obtener el preset"
    )

    public Activacion validatePassword(

            @RequestHeader("Order-Number")
            String numero,

            @RequestHeader("Password")
            String password

    ) throws NotFoundException,
             BusinessException,
             ConflictException {

        Orden orden = negocio.validatePassword(
            numero,
            clave(password)
        );

        return new Activacion(

            orden.getId(),

            orden.getCodigoExterno(),

            orden.getPresetKg()

        );
    }

    // ========================================
    // PUNTO 3 - RECEPCIÓN DE MEDICIONES
    // ========================================

    @PostMapping("/detalle")

    @Operation(
        summary = "Registrar una medición de una orden habilitada"
    )

    public ResponseEntity<Void> receiveLoadData(

            @RequestHeader("Order-Id")
            Long id,

            @RequestBody Medicion m

    ) throws NotFoundException,
             BusinessException,
             ConflictException {

        // Validar datos obligatorios

        if (
            id <= 0
            || m.masaAcomulada() == null
            || m.densidad() == null
            || m.temperatura() == null
            || m.caudal() == null
        ) {

            throw new IllegalArgumentException(
                "Se requieren ID válido y las cuatro mediciones"
            );
        }

        // Crear referencia a la orden

        Orden orden = new Orden();

        orden.setId(id);

        // Construir detalle

        DetalleOrden detalle = new DetalleOrden();

        detalle.setOrden(orden);

        detalle.setMasaAcomulada(
            m.masaAcomulada()
        );

        detalle.setDensidad(
            m.densidad()
        );

        detalle.setTemperatura(
            m.temperatura()
        );

        detalle.setCaudal(
            m.caudal()
        );

        return respuesta(
            negocio.receiveDetails(detalle)
        );
    }

    // ========================================
    // PUNTO 4 - CIERRE DE CARGA
    // ========================================

    @PostMapping("/close")

    @Operation(
        summary = "Cerrar la carga de la orden indicada"
    )

    public ResponseEntity<Void> closeOrder(

            @RequestHeader("Order-Number")
            String numero,

            @RequestHeader("Password")
            String password

    ) throws NotFoundException,
             BusinessException,
             ConflictException {

        return respuesta(

            negocio.closeOrder(
                numero,
                clave(password)
            )

        );
    }

    // ========================================
    // RESPUESTA CON ID DE ORDEN
    // ========================================

    private ResponseEntity<Void> respuesta(
            Orden orden) {

        return ResponseEntity
                .ok()
                .header(
                    "Order-Id",
                    orden.getId().toString()
                )
                .build();
    }

    // ========================================
    // MANEJO DE EXCEPCIONES
    // ========================================

    @ExceptionHandler({

        IllegalArgumentException.class,

        NotFoundException.class,

        ConflictException.class,

        BusinessException.class

    })

    public ResponseEntity<Map<String, String>>
            error(Exception e) {

        if (e instanceof BusinessException) {

            return ResponseEntity
                    .internalServerError()
                    .body(
                        Map.of(
                            "mensaje",
                            "Error al procesar la carga"
                        )
                    );
        }

        int estado =

            e instanceof NotFoundException

                ? 404

                : e instanceof ConflictException

                    ? 409

                    : 400;

        return ResponseEntity
                .status(estado)
                .body(
                    Map.of(
                        "mensaje",
                        e.getMessage()
                    )
                );
    }
}