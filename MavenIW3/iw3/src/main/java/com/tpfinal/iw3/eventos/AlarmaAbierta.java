package com.tpfinal.iw3.eventos;

import java.time.LocalDateTime;

public record AlarmaAbierta(

    Long ordenId,

    Integer numeroOrden,

    double temperatura,

    double umbral,

    LocalDateTime fecha

) {}