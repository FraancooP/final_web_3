package com.tpfinal.iw3.correo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "configuracion_correo")
@Getter
@Setter
public class ConfiguracionCorreo {

    @Id
    private String servidor;

    @Column(
        nullable = false,
        columnDefinition = "TEXT"
    )
    private String destinatarios;

}