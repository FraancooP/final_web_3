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
import com.tpfinal.iw3.model.business.interfaces.IClienteBusiness;
import com.tpfinal.iw3.model.dto.ClienteResponseDTO;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/clientes")
@Slf4j
@Tag(
    name = "Clientes",
    description = "Gestión de clientes del sistema"
)
public class ClienteRestController {

    @Autowired
    private IClienteBusiness clienteBusiness;

    /**
     * Obtiene todos los clientes registrados.
     */

    @Operation(
        summary = "Listar clientes",
        description = "Obtiene todos los clientes registrados"
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Clientes obtenidos correctamente"
        ),

        @ApiResponse(
            responseCode = "500",
            description = "Error interno del servidor"
        )

    })
    @Transactional(readOnly = true)
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ClienteResponseDTO>> listarClientes() {

        log.debug("REST Cliente: Listando clientes");

        try {

            List<ClienteResponseDTO> clientes = clienteBusiness
                    .list()
                    .stream()
                    .map(ClienteResponseDTO::desdeEntidad)
                    .toList();

            return ResponseEntity.ok(clientes);

        } catch (BusinessException e) {

            log.error("Error al listar clientes", e);

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .build();
        }
    }
}