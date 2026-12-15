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

import com.tpfinal.iw3.model.Chofer;
import com.tpfinal.iw3.model.business.excepciones.BusinessException;
import com.tpfinal.iw3.model.business.excepciones.DuplicateException;
import com.tpfinal.iw3.model.business.interfaces.IChoferBusiness;
import com.tpfinal.iw3.model.dto.ChoferResponseDTO;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.tpfinal.iw3.model.Chofer;
import com.tpfinal.iw3.model.business.excepciones.BusinessException;
import com.tpfinal.iw3.model.business.excepciones.DuplicateException;

import io.swagger.v3.oas.annotations.Operation;

import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/choferes")
@Slf4j
@Tag(name = "Choferes", description = "Gestión de choferes del sistema")
public class ChoferRestController {

    @Autowired
    private IChoferBusiness choferBusiness;

    /**
     * Obtiene todos los choferes registrados.
     */

    @Operation(summary = "Listar choferes", description = "Obtiene todos los choferes registrados")
    @ApiResponses(value = {

            @ApiResponse(responseCode = "200", description = "Choferes obtenidos correctamente"),

            @ApiResponse(responseCode = "500", description = "Error interno del servidor")

    })
    @Transactional(readOnly = true)
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ChoferResponseDTO>> listarChoferes() {

        log.debug("REST Chofer: Listando choferes");

        try {

            List<ChoferResponseDTO> choferes = choferBusiness
                    .list()
                    .stream()
                    .map(ChoferResponseDTO::desdeEntidad)
                    .toList();

            return ResponseEntity.ok(choferes);

        } catch (BusinessException e) {

            log.error("Error al listar choferes", e);

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .build();
        }
    }

    public record CrearChoferRequest(
            String nombre,
            String apellido,
            String documento,
            String codigoExterno) {
    }

    public record ChoferCreadoResponse(Long id) {
    }

    public record ErrorAltaChofer(String mensaje) {
    }

    @Operation(summary = "Crear un chofer")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> crearChofer(@RequestBody CrearChoferRequest solicitud)
            throws BusinessException {

        Chofer chofer = new Chofer();
        chofer.setNombre(solicitud.nombre());
        chofer.setApellido(solicitud.apellido());
        chofer.setDocumento(solicitud.documento());
        chofer.setCodigoExterno(solicitud.codigoExterno());

        try {
            Chofer creado = choferBusiness.add(chofer);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new ChoferCreadoResponse(creado.getId()));

        } catch (DuplicateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ErrorAltaChofer(e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorAltaChofer(e.getMessage()));
        }
    }
}