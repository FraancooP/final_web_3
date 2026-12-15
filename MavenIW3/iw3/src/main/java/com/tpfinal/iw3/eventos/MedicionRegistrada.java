package com.tpfinal.iw3.eventos;

public record MedicionRegistrada(
        Long ordenId,
        Long detalleId,
        Long estampaTiempo,
        double masaAcumulada,
        double temperatura,
        double densidad,
        double caudal
) {}