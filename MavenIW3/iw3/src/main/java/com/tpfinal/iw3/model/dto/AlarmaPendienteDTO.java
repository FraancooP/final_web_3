package com.tpfinal.iw3.model.dto;

import java.time.LocalDateTime;

public record AlarmaPendienteDTO(
        Long id,
        Long ordenId,
        Integer numeroOrden,
        Double temperaturaRegistrada,
        Double umbralAplicado,
        LocalDateTime fechaDeteccion
) {}