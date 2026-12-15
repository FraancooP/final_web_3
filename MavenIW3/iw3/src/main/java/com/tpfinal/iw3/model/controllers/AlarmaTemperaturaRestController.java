package com.tpfinal.iw3.model.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.tpfinal.iw3.model.dto.AlarmaHistorialDTO;
import com.tpfinal.iw3.model.dto.AlarmaPendienteDTO;
import com.tpfinal.iw3.model.persistence.AlarmaTemperaturaRepository;
import com.tpfinal.iw3.model.persistence.OrdenRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/alarmas")
@Tag(
    name = "Alarmas de temperatura",
    description = "Consulta de alarmas pendientes e históricas"
)
@Slf4j
public class AlarmaTemperaturaRestController {

    private final AlarmaTemperaturaRepository alarmaRepository;

    private final OrdenRepository ordenRepository;

    public AlarmaTemperaturaRestController(
            AlarmaTemperaturaRepository alarmaRepository,
            OrdenRepository ordenRepository) {

        this.alarmaRepository = alarmaRepository;
        this.ordenRepository = ordenRepository;

    }

    // ========================================
    // ALARMAS PENDIENTES
    // ========================================

    @GetMapping(
        value = "/pendientes",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    @Operation(
        summary = "Listar alarmas pendientes",
        description = "Recupera las alarmas pendientes de aceptación"
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Alarmas recuperadas correctamente"
        ),

        @ApiResponse(
            responseCode = "403",
            description = "Usuario sin permisos"
        )

    })
    @Transactional(readOnly = true)
    public List<AlarmaPendienteDTO> listarPendientes() {

        log.debug("Consultando alarmas pendientes");

        return alarmaRepository.listarPendientes();

    }

    // ========================================
    // HISTORIAL DE ALARMAS POR ORDEN
    // ========================================

    @GetMapping(
        value = "/orden/{ordenId}",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERADOR')")
    @Operation(
        summary = "Obtener historial de alarmas de una orden",
        description = "Recupera alarmas pendientes y aceptadas, "
                    + "incluyendo temperatura, umbral, usuario "
                    + "y observación."
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Historial recuperado correctamente"
        ),

        @ApiResponse(
            responseCode = "404",
            description = "Orden inexistente"
        ),

        @ApiResponse(
            responseCode = "403",
            description = "Usuario sin permisos"
        )

    })
    @Transactional(readOnly = true)
    public List<AlarmaHistorialDTO> historialPorOrden(
            @PathVariable("ordenId") Long ordenId) {

        log.debug(
                "Consultando historial de alarmas de orden {}",
                ordenId
        );

        if (!ordenRepository.existsById(ordenId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Orden no encontrada"
            );

        }

        return alarmaRepository
                .findByOrden_IdOrderByFechaDeteccionDescIdDesc(
                        ordenId
                )
                .stream()
                .map(AlarmaHistorialDTO::desdeEntidad)
                .toList();

    }

}