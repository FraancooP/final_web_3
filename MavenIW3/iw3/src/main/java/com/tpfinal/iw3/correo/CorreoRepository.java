package com.tpfinal.iw3.correo;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CorreoRepository
        extends JpaRepository<ConfiguracionCorreo, String> {

}