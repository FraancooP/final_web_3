package com.tpfinal.iw3.model.persistence;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.tpfinal.iw3.model.EstadoOrden;
import com.tpfinal.iw3.model.Orden;

@Repository
public interface OrdenRepository
        extends JpaRepository<Orden, Long> {

    // ========================================
    // CONSULTAS GENERALES
    // ========================================

    Optional<Orden> findByNumeroOrden(
            Integer numeroOrden
    );

    Optional<Orden> findByEstado(
            String estado
    );

    Optional<Orden> findByContraActivacion(
            Integer contraActivacion
    );

    // ========================================
    // BUSCAR ORDEN PARA PESAJE - FIFO
    // ========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Orden> findByCamion_PatenteAndEstadoOrderByFechaRecepcionInicialAsc(
            String patente,
            EstadoOrden estado
    );

    // ========================================
    // VERIFICAR PRODUCTOS ASOCIADOS
    // ========================================

    boolean existsByProducto_Id(
            Long productoId
    );

    // ========================================
    // BLOQUEO PARA MEDICIONES
    // ========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select o
        from Orden o
        where o.id = :ordenId
    """)
    Optional<Orden> buscarPorIdParaMedicion(
            @Param("ordenId") Long ordenId
    );

    // ========================================
    // VALIDAR ORDEN Y CONTRASEÑA
    // ACTIVACIÓN Y CIERRE
    // ========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Orden> findByCodigoExternoAndContraActivacion(
            String codigoExterno,
            Integer contraActivacion
    );
}