package com.tpfinal.iw3.model.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tpfinal.iw3.model.AlarmaTemperatura;

import java.util.List;

import org.springframework.data.jpa.repository.Query;

import com.tpfinal.iw3.model.dto.AlarmaPendienteDTO;

public interface AlarmaTemperaturaRepository
        extends JpaRepository<AlarmaTemperatura, Long> {

    boolean existsByOrden_IdAndFechaAceptacionIsNull(Long ordenId);

    @Query("""
            select new com.tpfinal.iw3.model.dto.AlarmaPendienteDTO(
                a.id,
                o.id,
                o.numeroOrden,
                a.temperaturaRegistrada,
                a.umbralAplicado,
                a.fechaDeteccion
            )
            from AlarmaTemperatura a
            join a.orden o
            where a.fechaAceptacion is null
            order by a.fechaDeteccion desc, a.id desc
            """)
    List<AlarmaPendienteDTO> listarPendientes();

    /**
     * Recupera todas las alarmas de una orden,
     * ordenadas desde la más reciente.
     */
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {
            "orden",
            "aceptadaPor"
    })
    java.util.List<com.tpfinal.iw3.model.AlarmaTemperatura> findByOrden_IdOrderByFechaDeteccionDescIdDesc(
            Long ordenId);
}