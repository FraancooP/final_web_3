package com.tpfinal.iw3.auditoria;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CambioEstadoRepository
        extends JpaRepository<CambioEstado, Long> {

    List<CambioEstado> findByOrden_IdOrderByIdAsc(
            Long ordenId
    );
}