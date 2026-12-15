package com.tpfinal.iw3.model.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tpfinal.iw3.model.Camion;
import com.tpfinal.iw3.model.Cisterna;
import com.tpfinal.iw3.model.business.excepciones.BusinessException;
import com.tpfinal.iw3.model.business.excepciones.DuplicateException;
import com.tpfinal.iw3.model.business.interfaces.ICamionBusiness;
import com.tpfinal.iw3.model.dto.CamionResponseDTO;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.tpfinal.iw3.model.Camion;
import com.tpfinal.iw3.model.Cisterna;
import com.tpfinal.iw3.model.business.excepciones.BusinessException;
import com.tpfinal.iw3.model.business.excepciones.DuplicateException;

import io.swagger.v3.oas.annotations.Operation;

import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/camiones")
@Slf4j
@Tag(name = "Camiones", description = "Gestión de camiones del sistema")
public class CamionRestController {

    @Autowired
    private ICamionBusiness camionBusiness;

    /**
     * Obtiene todos los camiones registrados.
     */

    @Operation(summary = "Listar camiones", description = "Obtiene todos los camiones registrados")
    @ApiResponses(value = {

            @ApiResponse(responseCode = "200", description = "Camiones obtenidos correctamente"),

            @ApiResponse(responseCode = "500", description = "Error interno del servidor")

    })
    @Transactional(readOnly = true)
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<CamionResponseDTO>> listarCamiones() {

        log.debug("REST Camion: Listando camiones");

        try {

            List<CamionResponseDTO> camiones = camionBusiness
                    .list()
                    .stream()
                    .map(CamionResponseDTO::desdeEntidad)
                    .toList();

            return ResponseEntity.ok(camiones);

        } catch (BusinessException e) {

            log.error("Error al listar camiones", e);

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .build();
        }
    }

    public record CrearCisternaRequest(
            String codigoExterno,
            String nombre,
            Integer capacidad) {
    }

    public record CrearCamionRequest(
            String codigoExterno,
            String patente,
            String descripcion,
            List<CrearCisternaRequest> cisternas) {
    }

    public record ErrorAltaCamion(String mensaje) {
    }

    @Operation(summary = "Crear un camión con sus cisternas", description = "Registra el camión y sus cisternas en una sola transacción. "
            + "La capacidad de cada cisterna se expresa en litros.")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> crearCamion(@RequestBody CrearCamionRequest solicitud)
            throws BusinessException {

        if (solicitud.cisternas() == null || solicitud.cisternas().isEmpty()) {
            return ResponseEntity.badRequest().body(
                    new ErrorAltaCamion("Agregá al menos una cisterna."));
        }

        Camion camion = new Camion();
        camion.setCodigoExterno(solicitud.codigoExterno());
        camion.setPatente(solicitud.patente());
        camion.setDescripcion(solicitud.descripcion());

        for (CrearCisternaRequest item : solicitud.cisternas()) {
            if (item == null) {
                return ResponseEntity.badRequest().body(
                        new ErrorAltaCamion("Hay una cisterna vacía en la solicitud."));
            }

            Cisterna cisterna = new Cisterna();
            cisterna.setCodigoExterno(item.codigoExterno());
            cisterna.setNombre(item.nombre());
            cisterna.setCapacidad(item.capacidad());

            camion.getCisternas().add(cisterna);
        }

        try {
            Camion creado = camionBusiness.add(camion);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(CamionResponseDTO.desdeEntidad(creado));

        } catch (DuplicateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ErrorAltaCamion(e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorAltaCamion(e.getMessage()));
        }
    }
}