package com.tpfinal.iw3.auth.controller;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import com.tpfinal.iw3.auth.model.User;
import com.tpfinal.iw3.auth.model.persistence.UserRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/usuarios")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Usuarios")
@RequiredArgsConstructor
public class UsuarioRestController {

    private final UserRepository cuentas;

    private final PasswordEncoder encoder;

    private final ApplicationEventPublisher eventos;

    private final EntityManager em;

    // ========================================
    // DTO PARA CREAR USUARIOS
    // ========================================

    public record Alta(

        String username,

        String email,

        String password,

        User.Rol rol,

        Boolean enabled

    ) {}

    // ========================================
    // DTO PARA MODIFICAR USUARIOS
    // ========================================

    public record Edicion(

        String username,

        String email,

        User.Rol rol,

        Boolean enabled,

        Long version

    ) {}

    // ========================================
    // EVENTO DE MODIFICACIÓN
    // ========================================

    public record CuentaEditada(Long id) {}

    // ========================================
    // DTO DE ERROR
    // ========================================

    public record ErrorResponse(String mensaje) {}

    // ========================================
    // DTO DE RESPUESTA
    // ========================================

    public record Respuesta(

        Long userId,

        String username,

        String email,

        User.Rol rol,

        boolean enabled,

        long version

    ) {

        static Respuesta de(User usuario) {

            return new Respuesta(

                usuario.getIdUser(),

                usuario.getUsername(),

                usuario.getEmail(),

                usuario.getRol(),

                usuario.isEnabled(),

                usuario.getVersionCuenta()

            );

        }

    }

    // ========================================
    // LISTAR USUARIOS
    // ========================================

    @GetMapping
    @Operation(
        summary = "Listar cuentas internas y externas"
    )
    public List<Respuesta> listar() {

        return cuentas.findAll(
                Sort.by("username")
            )
            .stream()
            .map(Respuesta::de)
            .toList();

    }

    // ========================================
    // VALIDACIÓN DE DATOS
    // ========================================

    private boolean valido(
            String nombre,
            String correo) {

        return nombre != null

                && nombre.strip().matches(
                    "[a-zA-Z0-9._-]{1,100}"
                )

                && correo != null

                && correo.strip().length() <= 255

                && correo.strip().matches(
                    "[^\\s@]+@[^\\s@]+\\.[^\\s@]+"
                );

    }

    // ========================================
    // ASIGNAR DATOS
    // ========================================

    private void asignar(
            User usuario,
            String nombre,
            String correo,
            User.Rol rol,
            boolean habilitada) {

        usuario.setUsername(
                nombre.strip()
        );

        usuario.setEmail(
                correo.strip().toLowerCase(Locale.ROOT)
        );

        usuario.setRol(rol);

        usuario.setEnabled(habilitada);

    }

    // ========================================
    // CREAR USUARIO
    // ========================================

    @PostMapping
    @Operation(
        summary = "Crear una cuenta"
    )
    public ResponseEntity<?> crear(
            @RequestBody Alta datos) {

        if (!valido(
                datos.username(),
                datos.email())) {

            return ResponseEntity.badRequest()
                    .body(new ErrorResponse(
                        "Revisá el usuario y el correo."
                    ));

        }

        String clave = datos.password();

        if (clave == null
                || clave.isBlank()
                || clave.length() < 8
                || clave.getBytes(
                    StandardCharsets.UTF_8
                ).length > 72) {

            return ResponseEntity.badRequest()
                    .body(new ErrorResponse(
                        "La contraseña requiere al menos "
                        + "8 caracteres y hasta 72 bytes."
                    ));

        }

        User usuario = new User();

        asignar(

            usuario,

            datos.username(),

            datos.email(),

            datos.rol() == null
                ? User.Rol.OPERADOR
                : datos.rol(),

            datos.enabled() == null
                || datos.enabled()

        );

        usuario.setPassword(
                encoder.encode(clave)
        );

        User creado = cuentas.saveAndFlush(usuario);

        return ResponseEntity
                .status(201)
                .body(Respuesta.de(creado));

    }

    // ========================================
    // MODIFICAR USUARIO
    // ========================================

    @PutMapping("/{id}")
    @Transactional
    @Operation(
        summary = "Modificar datos, rol y habilitación"
    )
    public ResponseEntity<?> editar(

            @PathVariable("id") Long id,

            @RequestBody Edicion datos,

            @AuthenticationPrincipal User actual) {

        // Impedir modificar la propia cuenta

        if (actual == null ||
                id.equals(actual.getIdUser())) {

            return ResponseEntity
                    .status(403)
                    .body(new ErrorResponse(
                        "Elegí otra cuenta."
                    ));

        }

        // Validar formulario

        if (!valido(
                datos.username(),
                datos.email())

                || datos.rol() == null

                || datos.enabled() == null

                || datos.version() == null) {

            return ResponseEntity.badRequest()
                    .body(new ErrorResponse(
                        "Revisá los datos enviados."
                    ));

        }

        // Verificar el administrador que realiza
        // la modificación

        User admin = em.find(

            User.class,

            actual.getIdUser(),

            LockModeType.OPTIMISTIC

        );

        if (admin == null
                || admin.getRol() != User.Rol.ADMIN
                || !User.VALIDATION_OK.equals(
                    admin.validate()
                )) {

            return ResponseEntity
                    .status(403)
                    .build();

        }

        // Buscar usuario objetivo

        User usuario = cuentas.findById(id)
                .orElse(null);

        if (usuario == null) {

            return ResponseEntity
                    .notFound()
                    .build();

        }

        // Detectar cambios simultáneos

        if (usuario.getVersionCuenta()
                != datos.version()) {

            return conflicto();

        }

        // Actualizar datos

        asignar(

            usuario,

            datos.username(),

            datos.email(),

            datos.rol(),

            datos.enabled()

        );

        cuentas.flush();

        // Notificar que la cuenta cambió

        if (usuario.getVersionCuenta()
                != datos.version()) {

            eventos.publishEvent(
                    new CuentaEditada(id)
            );

        }

        return ResponseEntity.ok(
                Respuesta.de(usuario)
        );

    }

    // ========================================
    // CONTROL DE MODIFICACIONES SIMULTÁNEAS
    // ========================================

    @ExceptionHandler(
        OptimisticLockingFailureException.class
    )
    public ResponseEntity<ErrorResponse> conflicto() {

        return ResponseEntity
                .status(409)
                .body(new ErrorResponse(
                    "La cuenta cambió. "
                    + "Volvé a cargar la lista."
                ));

    }

    // ========================================
    // CONTROL DE DUPLICADOS
    // ========================================

    @ExceptionHandler(
        DataIntegrityViolationException.class
    )
    public ResponseEntity<ErrorResponse> duplicado(
            DataIntegrityViolationException e) {

        if (e.getMostSpecificCause()
                instanceof SQLException sql

                && sql.getErrorCode() == 1062) {

            return ResponseEntity
                    .status(409)
                    .body(new ErrorResponse(
                        "Usuario o correo ya registrado."
                    ));

        }

        throw e;

    }

}