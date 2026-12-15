package com.tpfinal.iw3.model.business.implementaciones;

import java.util.List;
import java.util.Optional;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import com.tpfinal.iw3.model.Camion;
import com.tpfinal.iw3.model.Cisterna;

import com.tpfinal.iw3.model.business.excepciones.BusinessException;
import com.tpfinal.iw3.model.business.excepciones.DuplicateException;
import com.tpfinal.iw3.model.business.excepciones.NotFoundException;

import com.tpfinal.iw3.model.business.interfaces.ICamionBusiness;

import com.tpfinal.iw3.model.persistence.CamionRepository;
import com.tpfinal.iw3.model.persistence.CisternaRepository;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class CamionBusiness implements ICamionBusiness {

    // ========================================
    // DEPENDENCIAS
    // ========================================

    @Autowired
    private CamionRepository camionDAO;

    @Autowired
    private CisternaRepository cisternaDAO;

    // ========================================
    // LISTAR CAMIONES
    // ========================================

    @Override
    public List<Camion> list() throws BusinessException {

        try {

            return camionDAO.findAll();

        } catch (Exception e) {

            log.error("Error al listar camiones", e);

            throw BusinessException.builder()
                    .ex(e)
                    .build();
        }
    }

    // ========================================
    // BUSCAR CAMIÓN POR PATENTE
    // ========================================

    @Override
    public Camion load(String patente)
            throws BusinessException, NotFoundException {

        Optional<Camion> camionEncontrado;

        try {

            camionEncontrado =
                    camionDAO.findByPatente(patente);

        } catch (Exception e) {

            log.error("Error al buscar camión por patente", e);

            throw BusinessException.builder()
                    .ex(e)
                    .build();
        }

        if (camionEncontrado.isEmpty()) {

            throw NotFoundException.builder()
                    .message(
                        "No se encontró el camión con patente = "
                        + patente
                    )
                    .build();
        }

        return camionEncontrado.get();
    }

    // ========================================
    // BUSCAR CAMIÓN POR ID
    // ========================================

    @Override
    public Camion load(long id)
            throws BusinessException, NotFoundException {

        Optional<Camion> camionEncontrado;

        try {

            camionEncontrado = camionDAO.findById(id);

        } catch (Exception e) {

            log.error("Error al buscar camión por ID", e);

            throw BusinessException.builder()
                    .ex(e)
                    .build();
        }

        if (camionEncontrado.isEmpty()) {

            throw NotFoundException.builder()
                    .message(
                        "No se encontró el camión con ID = "
                        + id
                    )
                    .build();
        }

        return camionEncontrado.get();
    }

    // ========================================
    // CREAR CAMIÓN CON CISTERNAS
    // ========================================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Camion add(Camion camion)
            throws DuplicateException, BusinessException {

        // Validar patente

        if (camion.getPatente() == null ||
            camion.getPatente().isBlank()) {

            throw new IllegalArgumentException(
                "La patente es obligatoria"
            );
        }

        camion.setPatente(
            camion.getPatente()
                .trim()
                .toUpperCase(Locale.ROOT)
        );

        if (camion.getPatente().length() > 10) {

            throw new IllegalArgumentException(
                "La patente admite hasta 10 caracteres"
            );
        }

        // Validar código externo

        if (camion.getCodigoExterno() == null ||
            camion.getCodigoExterno().isBlank() ||
            camion.getCodigoExterno().trim().length() > 50) {

            throw new IllegalArgumentException(
                "El código externo debe tener entre 1 y 50 caracteres"
            );
        }

        camion.setCodigoExterno(
            camion.getCodigoExterno().trim()
        );

        // Verificar patente duplicada

        if (camionDAO.findByPatente(
                camion.getPatente()).isPresent()) {

            throw new DuplicateException(
                "Ya existe un camión con esa patente"
            );
        }

        // Verificar código externo duplicado

        if (camionDAO.findByCodigoExterno(
                camion.getCodigoExterno()).isPresent()) {

            throw new DuplicateException(
                "Ya existe un camión con ese código externo"
            );
        }

        // Validar existencia de cisternas

        if (camion.getCisternas() == null ||
            camion.getCisternas().isEmpty()) {

            throw new IllegalArgumentException(
                "Debe agregar al menos una cisterna"
            );
        }

        // Conjunto para detectar códigos repetidos

        Set<String> codigos = new HashSet<>();

        for (Cisterna cisterna : camion.getCisternas()) {

            // Validar capacidad

            if (cisterna.getCapacidad() == null ||
                cisterna.getCapacidad() <= 0) {

                throw new IllegalArgumentException(
                    "La capacidad debe ser mayor a cero"
                );
            }

            // Validar código de cisterna

            if (cisterna.getCodigoExterno() == null ||
                cisterna.getCodigoExterno().isBlank() ||
                cisterna.getCodigoExterno().trim().length() > 50) {

                throw new IllegalArgumentException(
                    "Código de cisterna inválido"
                );
            }

            String codigo =
                    cisterna.getCodigoExterno().trim();

            cisterna.setCodigoExterno(codigo);

            // Evitar códigos repetidos en el formulario

            if (!codigos.add(
                    codigo.toUpperCase(Locale.ROOT))) {

                throw new DuplicateException(
                    "Código de cisterna repetido: " + codigo
                );
            }

            // Evitar códigos existentes en la BD

            if (cisternaDAO.findByCodigoExterno(
                    codigo).isPresent()) {

                throw new DuplicateException(
                    "Ya existe la cisterna " + codigo
                );
            }

            // Asociar la cisterna con el camión

            cisterna.setCamion(camion);
        }

        // Persistir camión y cisternas

        try {

            return camionDAO.saveAndFlush(camion);

        } catch (DataIntegrityViolationException e) {

            throw e;

        } catch (Exception e) {

            log.error("Error al crear camión", e);

            throw new BusinessException(
                "Error al crear el camión"
            );
        }
    }

    // ========================================
    // MODIFICAR CAMIÓN
    // ========================================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Camion update(Camion camion)
            throws NotFoundException,
                   DuplicateException,
                   BusinessException {

        // Verificar que exista el camión

        if (camion.getId() == null) {

            throw new IllegalArgumentException(
                "El ID del camión es obligatorio"
            );
        }

        Camion existente = load(camion.getId());

        // Validar patente

        if (camion.getPatente() == null ||
            camion.getPatente().isBlank()) {

            throw new IllegalArgumentException(
                "La patente es obligatoria"
            );
        }

        String patente = camion.getPatente()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (patente.length() > 10) {

            throw new IllegalArgumentException(
                "La patente admite hasta 10 caracteres"
            );
        }

        // Verificar patente duplicada

        Optional<Camion> camionEncontrado =
                camionDAO.findByPatenteAndIdNot(
                    patente,
                    camion.getId()
                );

        if (camionEncontrado.isPresent()) {

            throw new DuplicateException(
                "Ya existe un camión con esa patente"
            );
        }

        // Validar código externo

        if (camion.getCodigoExterno() == null ||
            camion.getCodigoExterno().isBlank() ||
            camion.getCodigoExterno().trim().length() > 50) {

            throw new IllegalArgumentException(
                "Código externo inválido"
            );
        }

        String codigo =
                camion.getCodigoExterno().trim();

        Optional<Camion> codigoEncontrado =
                camionDAO.findByCodigoExterno(codigo);

        if (codigoEncontrado.isPresent() &&
            !codigoEncontrado.get().getId()
                .equals(camion.getId())) {

            throw new DuplicateException(
                "Ya existe un camión con ese código externo"
            );
        }

        // Actualizar información general
        // conservando las cisternas existentes

        existente.setPatente(patente);

        existente.setDescripcion(
            camion.getDescripcion()
        );

        existente.setCodigoExterno(codigo);

        try {

            return camionDAO.saveAndFlush(existente);

        } catch (DataIntegrityViolationException e) {

            throw e;

        } catch (Exception e) {

            log.error("Error al actualizar camión", e);

            throw new BusinessException(
                "Error al actualizar el camión"
            );
        }
    }

    // ========================================
    // ELIMINAR CAMIÓN POR OBJETO
    // ========================================

    @Override
    public void delete(Camion camion)
            throws NotFoundException, BusinessException {

        delete(camion.getId());
    }

    // ========================================
    // ELIMINAR CAMIÓN POR ID
    // ========================================

    @Override
    public void delete(long id)
            throws NotFoundException, BusinessException {

        load(id);

        try {

            camionDAO.deleteById(id);

        } catch (Exception e) {

            log.error("Error al eliminar camión", e);

            throw BusinessException.builder()
                    .message("Error al eliminar el camión")
                    .build();
        }
    }

}