package com.tpfinal.iw3.model.business.implementaciones;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.tpfinal.iw3.model.Chofer;
import com.tpfinal.iw3.model.business.excepciones.BusinessException;
import com.tpfinal.iw3.model.business.excepciones.DuplicateException;
import com.tpfinal.iw3.model.business.excepciones.NotFoundException;
import com.tpfinal.iw3.model.business.interfaces.IChoferBusiness;
import com.tpfinal.iw3.model.persistence.ChoferRepository;
import java.sql.SQLException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class ChoferBusiness implements IChoferBusiness {

    @Autowired
    private ChoferRepository choferDAO;

    @Override
    public List<Chofer> list() throws BusinessException {
        try {
            return choferDAO.findAll();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw BusinessException.builder().ex(e).build();
        }
    }

    @Override
    public Chofer load(long id) throws BusinessException, NotFoundException {

        Optional<Chofer> choferEncontrado;

        try {
            choferEncontrado = choferDAO.findById(id);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw BusinessException.builder().ex(e).build();
        }

        if (choferEncontrado.isEmpty()) {
            throw NotFoundException.builder().message("No se encontro el chofer con id = " + id).build();
        }

        return choferEncontrado.get();
    }

    @Override
    public Chofer load(String documento) throws BusinessException, NotFoundException {

        Optional<Chofer> choferEncontrado;

        try {
            choferEncontrado = choferDAO.findByDocumento(documento);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw BusinessException.builder().ex(e).build();
        }

        if (choferEncontrado.isEmpty()) {
            throw NotFoundException.builder().message("No se encontro el chofer con documento = " + documento).build();
        }

        return choferEncontrado.get();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Chofer add(Chofer chofer) throws BusinessException, DuplicateException {
        if (chofer == null) {
            throw new IllegalArgumentException("Los datos del chofer son obligatorios");
        }

        if (chofer.getId() != null) {
            throw new IllegalArgumentException("El ID del chofer se genera al crearlo");
        }

        if (chofer.getNombre() == null || chofer.getNombre().isBlank()
                || chofer.getApellido() == null || chofer.getApellido().isBlank()) {
            throw new IllegalArgumentException("El nombre y el apellido son obligatorios");
        }

        if (chofer.getDocumento() == null || chofer.getDocumento().isBlank()) {
            throw new IllegalArgumentException("El documento es obligatorio");
        }

        if (chofer.getCodigoExterno() == null || chofer.getCodigoExterno().isBlank()) {
            throw new IllegalArgumentException("El código externo es obligatorio");
        }

        chofer.setNombre(chofer.getNombre().strip());
        chofer.setApellido(chofer.getApellido().strip());
        chofer.setDocumento(chofer.getDocumento().strip());
        chofer.setCodigoExterno(chofer.getCodigoExterno().strip());

        if (chofer.getCodigoExterno().length() > 50) {
            throw new IllegalArgumentException("El código externo admite hasta 50 caracteres");
        }

        try {
            if (choferDAO.findByDocumento(chofer.getDocumento()).isPresent()) {
                throw DuplicateException.builder()
                        .message("Ya existe un chofer con ese documento")
                        .build();
            }

            if (choferDAO.findByCodigoExterno(chofer.getCodigoExterno()).isPresent()) {
                throw DuplicateException.builder()
                        .message("Ya existe un chofer con ese código externo")
                        .build();
            }

            return choferDAO.saveAndFlush(chofer);

        } catch (DataIntegrityViolationException e) {
            // Dos solicitudes simultáneas pueden superar las consultas previas.
            if (e.getMostSpecificCause() instanceof SQLException sql
                    && sql.getErrorCode() == 1062) {
                throw DuplicateException.builder()
                        .message("Ya existe un chofer con ese documento o código externo")
                        .build();
            }

            log.error("Error de integridad al crear el chofer", e);
            throw BusinessException.builder().ex(e).build();

        } catch (DataAccessException e) {
            log.error("Error de base de datos al crear el chofer", e);
            throw BusinessException.builder().ex(e).build();
        }
    }

    @Override
    public Chofer update(Chofer chofer) throws NotFoundException, BusinessException, DuplicateException {

        // load(chofer.getId());
        Optional<Chofer> choferEncontrado;

        Optional<Chofer> choferExistente;

        try {
            choferExistente = choferDAO.findById(chofer.getId());
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw BusinessException.builder().message("Error al buscar por Id").build();
        }

        if (choferExistente.isEmpty()) {
            throw NotFoundException.builder().message("El chofer no existe").build();
        }

        try {
            choferEncontrado = choferDAO.findByDocumentoAndIdNot(chofer.getDocumento(), chofer.getId());
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw BusinessException.builder().ex(e).build();
        }

        if (choferEncontrado.isPresent()) {
            throw DuplicateException.builder().message("Ya existe un chofer con documento = " + chofer.getDocumento())
                    .build();
        }

        try {
            return choferDAO.save(chofer);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            // throw BusinessException.builder().ex(e).build();
            throw BusinessException.builder().message("Error al actualizar chofer existente").build();
        }

    }

    @Override
    public void delete(long id) throws BusinessException, NotFoundException {

        load(id);
        try {
            choferDAO.deleteById(id);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw BusinessException.builder().message("Error al eliminar el chofer").build();
        }
    }

    @Override
    public void delete(Chofer chofer) throws BusinessException, NotFoundException {
        delete(chofer.getId());
    }
}
