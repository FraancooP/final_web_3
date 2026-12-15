package com.tpfinal.iw3.integration.cli3.model.business.interfaces;

import com.tpfinal.iw3.model.DetalleOrden;
import com.tpfinal.iw3.model.Orden;

import com.tpfinal.iw3.model.business.excepciones.BusinessException;
import com.tpfinal.iw3.model.business.excepciones.ConflictException;
import com.tpfinal.iw3.model.business.excepciones.NotFoundException;

/**
 * Lógica de negocio del sistema externo CLI3.
 *
 * Responsable de la activación, recepción
 * de mediciones y cierre de carga.
 */
public interface IOrdenCli3Business {

    /**
     * Valida el número externo de orden
     * y la contraseña de activación.
     */
    Orden validatePassword(
            String numero,
            Integer password
    ) throws NotFoundException,
             BusinessException,
             ConflictException;

    /**
     * Recibe una medición válida de carga.
     */
    Orden receiveDetails(
            DetalleOrden detalle
    ) throws NotFoundException,
             BusinessException,
             ConflictException;

    /**
     * Cierra la recepción de mediciones
     * y cambia la orden al estado 3.
     */
    Orden closeOrder(
            String numero,
            Integer password
    ) throws NotFoundException,
             BusinessException,
             ConflictException;
}