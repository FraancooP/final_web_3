package com.tpfinal.iw3.integration.cli3.model.business.implementaciones;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tpfinal.iw3.integration.cli3.model.business.interfaces.IOrdenCli3Business;
import com.tpfinal.iw3.model.DetalleOrden;
import com.tpfinal.iw3.model.EstadoOrden;
import com.tpfinal.iw3.model.Orden;
import com.tpfinal.iw3.model.business.excepciones.BusinessException;
import com.tpfinal.iw3.model.business.excepciones.ConflictException;
import com.tpfinal.iw3.model.business.excepciones.NotFoundException;
import com.tpfinal.iw3.model.persistence.DetalleOrdenRepository;
import com.tpfinal.iw3.model.persistence.OrdenRepository;
import com.tpfinal.iw3.model.AlarmaTemperatura;
import com.tpfinal.iw3.model.persistence.AlarmaTemperaturaRepository;
import org.springframework.context.ApplicationEventPublisher;
import com.tpfinal.iw3.eventos.MedicionRegistrada;
import com.tpfinal.iw3.auditoria.AuditoriaOrden;

import lombok.extern.slf4j.Slf4j;

/**
 * Implementación de la lógica de negocio para CLI3 (Sistema de Control de
 * Carga).
 * 
 * FLUJO DEL PUNTO 3 (según consigna):
 * 1. Chofer ingresa contraseña de 5 dígitos en dispositivo CLI3
 * 2. Sistema valida contraseña (estado se MANTIENE en CON_PESAJE_INICIAL)
 * 3. Dispositivo CLI3 envía datos periódicos de carga (masa, densidad, temp,
 * caudal)
 * 4. Sistema almacena TODOS los detalles conforme se reciben
 * 5. Al finalizar, dispositivo CLI3 cierra orden (estado cambia a
 * CERRADA_PARA_CARGAR)
 * 
 * ESTADOS:
 * - Antes de validar password: CON_PESAJE_INICIAL
 * - Después de validar password: CON_PESAJE_INICIAL (NO cambia)
 * - Durante la carga (envío detalles): CON_PESAJE_INICIAL
 * - Después de cerrar orden: CERRADA_PARA_CARGAR
 * - Después de pesaje final (Punto 5): FINALIZADA
 * 
 * IMPORTANTE: La orden NO pasa a FINALIZADA en CLI3.closeOrder().
 * El estado FINALIZADA se alcanza en el Punto 5 (pesaje final - CLI2).
 * 
 * NOTA: Por el momento se almacenan TODOS los registros que llegan.
 * La configuración de frecuencia de almacenamiento es opcional y se
 * implementará después.
 */
@Service
@Slf4j
public class OrdenCli3Business implements IOrdenCli3Business {

    @Autowired
    private OrdenRepository ordenRepository;

    @Autowired
    private DetalleOrdenRepository detalleOrdenRepository;

    @Autowired
    private AlarmaTemperaturaRepository alarmaTemperaturaRepository;

    @Autowired
    private ApplicationEventPublisher eventos;

    @Autowired
    private AuditoriaOrden auditoria;

    // ========================================
    // BUSCAR ORDEN Y VALIDAR CONTRASEÑA
    // ========================================

    private Orden buscarOrden(
            String numero,
            Integer password)
            throws NotFoundException,
            ConflictException {

        if (numero == null
                || numero.isBlank()
                || password == null
                || password < 10000
                || password > 99999) {

            throw new IllegalArgumentException(
                    "Número de orden o clave inválidos");
        }

        // Construir el código externo siguiendo
        // el formato utilizado por CLI1.

        String codigo = "CLI1-" + numero.trim();

        Orden orden = ordenRepository

                .findByCodigoExternoAndContraActivacion(
                        codigo,
                        password)

                .filter(o -> codigo.equals(o.getCodigoExterno()))

                .orElseThrow(() -> new NotFoundException(
                        "La orden y la clave no coinciden"));

        // Verificar estado de la orden

        if (orden.getEstado() != EstadoOrden.CON_PESAJE_INICIAL) {

            throw new ConflictException(
                    "La orden no está en estado de carga");
        }

        return orden;
    }

    /**
     * PUNTO 3.1: Valida contraseña y habilita la carga.
     * 
     * Flujo:
     * 1. Buscar orden por contraseña
     * 2. Validar estado = CON_PESAJE_INICIAL
     * 3. NO cambia el estado (se mantiene en CON_PESAJE_INICIAL)
     * 4. Registrar fechaInicioCarga
     * 5. Retornar datos para dispositivo CLI3 (id, password, preset)
     * 
     * IMPORTANTE: El estado NO cambia aquí.
     * Se mantiene en CON_PESAJE_INICIAL hasta que se cierre la orden.
     */
    /**
     * Valida el número externo de orden y
     * la contraseña de activación.
     *
     * Registra la primera activación exitosa.
     * Mantiene el estado CON_PESAJE_INICIAL.
     */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Orden validatePassword(
            String numero,
            Integer password)

            throws NotFoundException,
            BusinessException,
            ConflictException {

        log.info(
                "CLI3: Validando activación de orden {}",
                numero);

        // 1. Validar número, clave y estado

        Orden orden = buscarOrden(
                numero,
                password);

        // 2. Validar preset

        if (orden.getPresetKg() == null
                || orden.getPresetKg() <= 0) {

            throw new ConflictException(
                    "La orden no tiene un preset válido");
        }

        // 3. Registrar exclusivamente
        // la primera activación exitosa

        if (orden.getFechaActivacion() == null) {

            orden.setFechaActivacion(
                    LocalDateTime.now());

        }

        log.info(
                "CLI3: Orden {} habilitada para carga",
                orden.getNumeroOrden());

        return orden;
    }

    /**
     * PUNTO 3.2: Recibe y almacena datos de carga en tiempo real.
     * 
     * Flujo:
     * 1. Buscar orden por ID
     * 2. Validar estado = CON_PESAJE_INICIAL (durante la carga activa)
     * 3. Validar datos entrantes (masa creciente, caudal positivo)
     * 4. Guardar detalle en BD (TODOS los registros que llegan)
     * 5. Actualizar últimos valores en cabecera
     * 
     * SIMPLIFICACIÓN: Se almacenan TODOS los registros conforme se reciben.
     * La configuración de frecuencia se implementará después.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Orden receiveDetails(DetalleOrden detalle)
            throws NotFoundException, BusinessException, ConflictException {

        // long currentTime = System.currentTimeMillis();

        log.debug("CLI3: Recibiendo detalle de carga: ordenId={}, masa={}, densidad={}, temp={}, caudal={}",
                detalle.getOrden().getId(), detalle.getMasaAcomulada(),
                detalle.getDensidad(), detalle.getTemperatura(), detalle.getCaudal());

        // 1. Buscar orden
        Long ordenId = detalle.getOrden().getId();
        Optional<Orden> ordenOpt;
        try {
            ordenOpt = ordenRepository.buscarPorIdParaMedicion(ordenId);
        } catch (Exception e) {
            log.error("CLI3: Error al buscar orden id={}: {}", ordenId, e.getMessage(), e);
            throw new BusinessException("Error al recuperar orden", e);
        }

        if (ordenOpt.isEmpty()) {
            log.error("CLI3: No se encontró orden con id={}", ordenId);
            throw new NotFoundException("Orden no encontrada con id: " + ordenId);
        }

        Orden orden = ordenOpt.get();

        // 2. Validar estado - debe estar en CON_PESAJE_INICIAL (carga activa)
        if (orden.getEstado() != EstadoOrden.CON_PESAJE_INICIAL) {
            log.error("CLI3: Estado inválido. Esperado=CON_PESAJE_INICIAL, Actual={}", orden.getEstado());
            throw new ConflictException(
                    "Estado de orden inválido. Esperado: CON_PESAJE_INICIAL, Actual: " + orden.getEstado());
        }

        // ========================================
        // VERIFICAR ACTIVACIÓN PREVIA
        // ========================================

        if (orden.getFechaActivacion() == null) {

            throw new ConflictException(
                    "Primero debe validar la carga");
        }

        // ========================================
        // VALIDAR VALORES NUMÉRICOS
        // ========================================

        if (

        !Double.isFinite(
                detalle.getMasaAcomulada())

                || !Double.isFinite(
                        detalle.getCaudal())

                || !Double.isFinite(
                        detalle.getTemperatura())

                || !Double.isFinite(
                        detalle.getDensidad())

        ) {

            throw new ConflictException(
                    "Las mediciones deben ser números finitos");
        }

        // ========================================
        // VALIDAR DENSIDAD SEGÚN CONSIGNA
        // ========================================

        if (

        detalle.getDensidad() < 0

                || detalle.getDensidad() > 1

        ) {

            throw new ConflictException(
                    "La densidad debe estar entre 0 y 1");
        }

        // 3. Validar caudal (debe ser > 0, descartamos si es <= 0)
        if (detalle.getCaudal() <= 0) {
            log.warn("CLI3: Caudal inválido ({} kg/h), descartando registro para orden={}",
                    detalle.getCaudal(), ordenId);
            throw new ConflictException("Caudal inválido: " + detalle.getCaudal() + ". Debe ser mayor a 0.");
        }

        // 3.1 Validar masa acumulada (debe ser > 0 y creciente)
        if (detalle.getMasaAcomulada() <= 0) {
            log.warn("CLI3: Masa acumulada inválida ({} kg), descartando registro para orden={}",
                    detalle.getMasaAcomulada(), ordenId);
            throw new ConflictException(
                    "Masa acumulada inválida: " + detalle.getMasaAcomulada() + ". Debe ser mayor a 0.");
        }

        // 3.2 Validar que la masa acumulada sea creciente (monotónica)
        if (orden.getUltimaMasaAcomulada() != null) {
            if (detalle.getMasaAcomulada() < orden.getUltimaMasaAcomulada()) {
                log.warn("CLI3: Masa acumulada decreció. Anterior={}, Nueva={}, descartando registro",
                        orden.getUltimaMasaAcomulada(), detalle.getMasaAcomulada());
                throw new ConflictException(
                        "Masa acumulada inválida. No puede decrecer. Anterior: " +
                                orden.getUltimaMasaAcomulada() + ", Nueva: " + detalle.getMasaAcomulada());
            }
        }

        // 4. Guardar detalle en BD (se almacenan TODOS los registros)
        Instant instanteMedicion = Instant.now();
        LocalDateTime fechaMedicion = LocalDateTime.ofInstant(instanteMedicion, ZoneId.systemDefault());
        detalle.setEstampaTiempo(instanteMedicion.toEpochMilli());
        detalle.setOrden(orden);

        try {
            detalle = detalleOrdenRepository.save(detalle);
            log.debug("CLI3: Detalle guardado en BD para orden={}, masa={} kg",
                    ordenId, detalle.getMasaAcomulada());
        } catch (Exception e) {
            log.error("CLI3: Error al guardar detalle: {}", e.getMessage(), e);
            throw new BusinessException("Error al almacenar detalle de carga", e);
        }

        // 5. Actualizar cabecera con últimos valores válidos
        orden.setUltimaMasaAcomulada((double) detalle.getMasaAcomulada());
        orden.setUltimaDensidad((double) detalle.getDensidad());
        orden.setUltimaTemperatura((double) detalle.getTemperatura());
        orden.setUltimoCaudal((double) detalle.getCaudal());
        if (orden.getFechaInicioCarga() == null) {
            orden.setFechaInicioCarga(fechaMedicion);
        }

        orden.setUltimaActualizacion(fechaMedicion);
        orden.setFechaFinCarga(fechaMedicion);

        // Guardar cambios de cabecera
        try {
            orden = ordenRepository.save(orden);
            log.debug("CLI3: Cabecera actualizada: ordenId={}, masa={} kg",
                    ordenId, orden.getUltimaMasaAcomulada());
        } catch (Exception e) {
            log.error("CLI3: Error al actualizar cabecera: {}", e.getMessage(), e);
            throw new BusinessException("Error al actualizar orden", e);
        }
        registrarAlarmaSiCorresponde(orden, detalle);

        eventos.publishEvent(new MedicionRegistrada(
                orden.getId(),
                detalle.getId(),
                detalle.getEstampaTiempo(),
                detalle.getMasaAcomulada(),
                detalle.getTemperatura(),
                detalle.getDensidad(),
                detalle.getCaudal()));

        return orden;
    }

    private void registrarAlarmaSiCorresponde(
            Orden orden,
            DetalleOrden detalle) {

        // ========================================
        // OBTENER UMBRAL DEL PRODUCTO
        // ========================================

        Number umbral = orden.getProducto()
                .getUmbralTemperatura();

        if (umbral == null) {
            return;
        }

        // ========================================
        // RECUPERAR TEMPERATURA REGISTRADA
        // ========================================

        double temperatura = Double.parseDouble(
                Float.toString(
                        detalle.getTemperatura()));

        double limite = umbral.doubleValue();

        // No generar alarma si la temperatura
        // es inferior o igual al umbral.

        if (temperatura <= limite) {
            return;
        }

        // ========================================
        // EVITAR ALARMAS REPETIDAS
        // ========================================

        if (alarmaTemperaturaRepository
                .existsByOrden_IdAndFechaAceptacionIsNull(
                        orden.getId())) {
            return;
        }

        // ========================================
        // CREAR ALARMA
        // ========================================

        AlarmaTemperatura alarma = new AlarmaTemperatura();

        alarma.setOrden(orden);

        alarma.setTemperaturaRegistrada(
                temperatura);

        alarma.setUmbralAplicado(
                limite);

        alarma.setFechaDeteccion(
                orden.getUltimaActualizacion());

        // ========================================
        // GUARDAR EN BASE DE DATOS
        // ========================================

        alarmaTemperaturaRepository.save(alarma);

        // ========================================
        // PUBLICAR EVENTO
        // ========================================

        eventos.publishEvent(

                new com.tpfinal.iw3.eventos.AlarmaAbierta(

                        orden.getId(),

                        orden.getNumeroOrden(),

                        temperatura,

                        limite,

                        alarma.getFechaDeteccion()

                )

        );

        log.info(
                "CLI3: Alarma de temperatura para orden {}: {} °C, umbral {} °C",
                orden.getId(),
                temperatura,
                limite);
    }

    /**
     * PUNTO 3.3: Cierra la orden y bloquea recepción de nuevos datos.
     * 
     * Flujo:
     * 1. Buscar orden por CONTRASEÑA (misma que validó y habilitó la carga)
     * 2. Validar estado = CON_PESAJE_INICIAL (durante la carga)
     * 3. Cambiar estado a CERRADA_PARA_CARGAR
     * 4. Registrar fechaFinCarga
     * 5. Limpiar contraseña (seguridad)
     * 
     * IMPORTANTE: Aquí SÍ cambia el estado a CERRADA_PARA_CARGAR.
     * El cambio a FINALIZADA ocurre en el Punto 5 (pesaje final).
     */
    /**
     * PUNTO 4.
     *
     * Cierra la orden, impide nuevas mediciones
     * y registra el cambio de estado.
     */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Orden closeOrder(
            String numero,
            Integer password)

            throws NotFoundException,
            BusinessException,
            ConflictException {

        log.info(
                "CLI3: Cerrando carga de orden {}",
                numero);

        // 1. Buscar orden y validar credenciales

        Orden orden = buscarOrden(
                numero,
                password);

        // 2. Verificar activación previa

        if (orden.getFechaActivacion() == null) {

            throw new ConflictException(
                    "Primero debe validar la carga");
        }

        // 3. Cambiar estado y registrar auditoría

        auditoria.avanzar(

                orden,

                EstadoOrden.CERRADA_PARA_CARGAR,

                "CLI3",

                "Recepción de mediciones cerrada"

        );

        // 4. Invalidar contraseña de activación

        orden.setContraActivacion(null);

        // 5. Guardar cambios

        Orden guardada = ordenRepository.save(orden);

        log.info(
                "CLI3: Orden {} cerrada correctamente",
                guardada.getNumeroOrden());

        return guardada;
    }
}
