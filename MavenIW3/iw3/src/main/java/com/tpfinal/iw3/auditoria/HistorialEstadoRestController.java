package com.tpfinal.iw3.auditoria;

import java.time.LocalDateTime;
import java.util.List;

import com.tpfinal.iw3.model.EstadoOrden;
import com.tpfinal.iw3.model.persistence.OrdenRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ordenes")
@Tag(name = "Órdenes")
public class HistorialEstadoRestController {

    private final OrdenRepository ordenes;

    private final CambioEstadoRepository cambios;

    public HistorialEstadoRestController(
            OrdenRepository ordenes,
            CambioEstadoRepository cambios) {

        this.ordenes = ordenes;
        this.cambios = cambios;
    }

    // ========================================
    // DTO DE RESPUESTA
    // ========================================

    public record CambioDTO(

        Long id,

        EstadoOrden anterior,

        EstadoOrden nuevo,

        LocalDateTime fecha,

        String usuario,

        String proceso,

        String observacion

    ) {}

    // ========================================
    // CONSULTAR HISTORIAL DE ESTADOS
    // ========================================

    @GetMapping("/{ordenId}/estados")

    @PreAuthorize("hasAnyRole('ADMIN','OPERADOR')")

    @Operation(
        summary = "Consultar la auditoría de estados de una orden"
    )

    @ApiResponse(
        responseCode = "200",
        description = "Historial en orden de registro"
    )

    @ApiResponse(
        responseCode = "404",
        description = "Orden inexistente"
    )

    @Transactional(readOnly = true)

    public ResponseEntity<List<CambioDTO>> listar(
            @PathVariable("ordenId") Long ordenId) {

        if (!ordenes.existsById(ordenId)) {

            return ResponseEntity
                    .notFound()
                    .build();
        }

        var filas = cambios
                .findByOrden_IdOrderByIdAsc(ordenId)
                .stream()
                .map(c -> new CambioDTO(

                    c.getId(),

                    c.getAnterior(),

                    c.getNuevo(),

                    c.getFecha(),

                    c.getUsuario(),

                    c.getProceso(),

                    c.getObservacion()

                ))
                .toList();

        return ResponseEntity.ok(filas);
    }
}