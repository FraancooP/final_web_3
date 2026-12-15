package com.tpfinal.iw3.correo;

import java.util.Map;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/configuracion/correos")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Correos de alarma")
public class CorreoRestController {

    private final CorreoAlarmas servicio;

    public CorreoRestController(
            CorreoAlarmas servicio) {

        this.servicio = servicio;
    }

    // ========================================
    // DTO DE ENTRADA
    // ========================================

    public record Solicitud(

        String destinatarios

    ) {}

    // ========================================
    // CONSULTAR DESTINATARIOS
    // ========================================

    @GetMapping
    @Operation(
        summary = "Consultar destinatarios de las alarmas"
    )
    public CorreoAlarmas.Ajustes consultar() {

        return servicio.consultar();
    }

    // ========================================
    // MODIFICAR DESTINATARIOS
    // ========================================

    @PutMapping
    @Operation(
        summary = "Reemplazar destinatarios de las alarmas"
    )
    public ResponseEntity<?> guardar(
            @RequestBody Solicitud datos) {

        try {

            return ResponseEntity.ok(

                servicio.guardar(
                    datos.destinatarios()
                )

            );

        } catch (IllegalArgumentException e) {

            return ResponseEntity
                    .badRequest()
                    .body(
                        Map.of(
                            "mensaje",
                            e.getMessage()
                        )
                    );
        }
    }
}