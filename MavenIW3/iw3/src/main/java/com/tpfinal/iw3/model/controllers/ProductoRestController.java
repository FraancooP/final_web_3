package com.tpfinal.iw3.model.controllers;

import java.util.List;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import com.tpfinal.iw3.model.Producto;

import com.tpfinal.iw3.model.business.interfaces.IProductoBusiness;

import com.tpfinal.iw3.model.business.excepciones.BusinessException;
import com.tpfinal.iw3.model.business.excepciones.ConflictException;
import com.tpfinal.iw3.model.business.excepciones.DuplicateException;
import com.tpfinal.iw3.model.business.excepciones.NotFoundException;

import com.tpfinal.iw3.model.dto.ProductoRequestDTO;
import com.tpfinal.iw3.model.dto.ProductoResponseDTO;
import com.tpfinal.iw3.model.dto.UmbralRequestDTO;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/v1/productos")
@Tag(
    name = "Productos",
    description = "Productos, umbrales y densidad de referencia"
)
public class ProductoRestController {

    private final IProductoBusiness negocio;

    public ProductoRestController(
            IProductoBusiness negocio) {

        this.negocio = negocio;
    }

    // ========================================
    // VALIDAR TEMPERATURA
    // ========================================

    private void validarUmbral(Double valor) {

        if (
            valor == null ||
            !Double.isFinite(valor)
        ) {

            throw new IllegalArgumentException(
                "Ingresá un umbral válido"
            );
        }
    }

    // ========================================
    // VALIDAR Y COMPLETAR PRODUCTO
    // ========================================

    private void completar(
            Producto p,
            ProductoRequestDTO d)
            throws BusinessException,
                   DuplicateException {

        // Validar nombre

        if (
            d.nombre() == null ||
            d.nombre().isBlank() ||
            d.nombre().strip().length() > 255
        ) {

            throw new IllegalArgumentException(
                "El nombre debe tener entre 1 y 255 caracteres"
            );
        }

        // Validar código externo

        if (
            d.codigoExterno() == null ||
            d.codigoExterno().isBlank() ||
            d.codigoExterno().strip().length() > 50
        ) {

            throw new IllegalArgumentException(
                "El código debe tener entre 1 y 50 caracteres"
            );
        }

        // Validar temperatura

        validarUmbral(d.umbralTemperatura());

        // Validar densidad de referencia

        Double densidad = d.densidadReferenciaKgL();

        if (
            densidad != null &&
            (
                !Double.isFinite(densidad) ||
                densidad <= 0
            )
        ) {

            throw new IllegalArgumentException(
                "La densidad debe ser mayor que cero o quedar vacía"
            );
        }

        // Verificar duplicados

        String codigo = d.codigoExterno().strip();

        negocio.verificarCodigo(
            codigo,
            p.getId()
        );

        // Completar entidad

        p.setCodigoExterno(codigo);

        p.setNombre(
            d.nombre().strip()
        );

        p.setDescripcion(
            d.descripcion()
        );

        p.setUmbralTemperatura(
            d.umbralTemperatura()
        );

        p.setDensidadReferenciaKgL(
            densidad
        );
    }

    // ========================================
    // LISTAR PRODUCTOS
    // ========================================

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','OPERADOR')")
    @Operation(summary = "Listar productos")
    @Transactional(readOnly = true)
    public List<ProductoResponseDTO>
            listarProductos()
            throws BusinessException {

        return negocio.list()
                .stream()
                .map(ProductoResponseDTO::desdeEntidad)
                .toList();
    }

    // ========================================
    // OBTENER PRODUCTO POR ID
    // ========================================

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','OPERADOR')")
    @Operation(summary = "Obtener producto por ID")
    @ApiResponse(
        responseCode = "200",
        description = "Producto encontrado"
    )
    @ApiResponse(
        responseCode = "404",
        description = "Producto inexistente"
    )
    @Transactional(readOnly = true)
    public ProductoResponseDTO obtenerProducto(
            @PathVariable("id") Long id)
            throws BusinessException,
                   NotFoundException {

        return ProductoResponseDTO.desdeEntidad(
            negocio.load(id)
        );
    }

    // ========================================
    // CREAR PRODUCTO
    // ========================================

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @Operation(summary = "Crear producto")
    @ApiResponse(
        responseCode = "201",
        description = "Producto creado"
    )
    @ApiResponse(
        responseCode = "409",
        description = "Producto duplicado"
    )
    public ResponseEntity<ProductoResponseDTO>
            crearProducto(
                @RequestBody ProductoRequestDTO datos
            )
            throws BusinessException,
                   DuplicateException {

        Producto producto = new Producto();

        completar(producto, datos);

        Producto guardado =
                negocio.add(producto);

        log.info(
            "Producto creado: {}",
            guardado.getNombre()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                    ProductoResponseDTO
                        .desdeEntidad(guardado)
                );
    }

    // ========================================
    // MODIFICAR PRODUCTO
    // ========================================

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    @Operation(
        summary = "Modificar producto",
        description = "Reemplaza los datos del producto. "
            + "La densidad omitida o nula elimina la referencia."
    )
    @Transactional(rollbackFor = Exception.class)
    public ProductoResponseDTO modificarProducto(
            @PathVariable("id") Long id,
            @RequestBody ProductoRequestDTO datos)
            throws BusinessException,
                   NotFoundException,
                   DuplicateException {

        Producto producto = negocio.load(id);

        completar(producto, datos);

        return ProductoResponseDTO.desdeEntidad(
            negocio.update(producto)
        );
    }

    // ========================================
    // MODIFICAR ÚNICAMENTE EL UMBRAL
    // ========================================

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/umbral")
    @Operation(
        summary = "Modificar solo el umbral de temperatura"
    )
    @Transactional(rollbackFor = Exception.class)
    public ProductoResponseDTO modificarUmbral(
            @PathVariable("id") Long id,
            @RequestBody UmbralRequestDTO datos)
            throws BusinessException,
                   NotFoundException,
                   DuplicateException {

        validarUmbral(
            datos.umbralTemperatura()
        );

        Producto producto = negocio.load(id);

        producto.setUmbralTemperatura(
            datos.umbralTemperatura()
        );

        log.info(
            "Umbral modificado para producto {}",
            producto.getNombre()
        );

        return ProductoResponseDTO.desdeEntidad(
            negocio.update(producto)
        );
    }

    // ========================================
    // ELIMINAR PRODUCTO
    // ========================================

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @Operation(
        summary = "Eliminar producto sin referencias"
    )
    @ApiResponse(
        responseCode = "204",
        description = "Producto eliminado"
    )
    @ApiResponse(
        responseCode = "409",
        description = "Producto con referencias"
    )
    @Transactional(rollbackFor = Exception.class)
    public ResponseEntity<Void> eliminarProducto(
            @PathVariable("id") Long id)
            throws BusinessException,
                   NotFoundException,
                   ConflictException {

        negocio.load(id);

        negocio.verificarEliminacion(id);

        negocio.delete(id.longValue());

        return ResponseEntity
                .noContent()
                .build();
    }

    // ========================================
    // MANEJO DE EXCEPCIONES
    // ========================================

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> datosInvalidos(
            IllegalArgumentException e) {

        return ResponseEntity.badRequest()
                .body(
                    Map.of("mensaje", e.getMessage())
                );
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<?> noEncontrado(
            NotFoundException e) {

        return ResponseEntity.status(404)
                .body(
                    Map.of(
                        "mensaje",
                        "Producto no encontrado"
                    )
                );
    }

    @ExceptionHandler({
        DuplicateException.class,
        ConflictException.class
    })
    public ResponseEntity<?> conflicto(Exception e) {

        return ResponseEntity.status(409)
                .body(
                    Map.of("mensaje", e.getMessage())
                );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> integridad(
            DataIntegrityViolationException e) {

        return ResponseEntity.status(409)
                .body(
                    Map.of(
                        "mensaje",
                        "Producto con referencias o datos duplicados"
                    )
                );
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<?> errorInterno(
            BusinessException e) {

        log.error(
            "Error de negocio en productos",
            e
        );

        return ResponseEntity.status(500)
                .body(
                    Map.of(
                        "mensaje",
                        "Error interno al procesar el producto"
                    )
                );
    }
}