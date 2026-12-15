package com.tpfinal.iw3.model.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tpfinal.iw3.model.business.excepciones.BusinessException;
import com.tpfinal.iw3.model.business.interfaces.ICisternaBusiness;
import com.tpfinal.iw3.model.dto.CisternaResponseDTO;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/cisternas")
@Slf4j
@Tag(
    name = "Cisternas",
    description = "Gestión de cisternas del sistema"
)
public class CisternaRestController {

    @Autowired
    private ICisternaBusiness cisternaBusiness;

    /**
     * Obtiene todas las cisternas registradas.
     */

    @Operation(
        summary = "Listar cisternas",
        description = "Obtiene las cisternas y sus camiones asociados"
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Cisternas obtenidas correctamente"
        ),

        @ApiResponse(
            responseCode = "500",
            description = "Error interno del servidor"
        )

    })
    @Transactional(readOnly = true)
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<CisternaResponseDTO>> listarCisternas() {

        log.debug("REST Cisterna: Listando cisternas");

        try {

            List<CisternaResponseDTO> cisternas = cisternaBusiness
                    .list()
                    .stream()
                    .map(CisternaResponseDTO::desdeEntidad)
                    .toList();

            return ResponseEntity.ok(cisternas);

        } catch (BusinessException e) {

            log.error("Error al listar cisternas", e);

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .build();
        }
    }
}