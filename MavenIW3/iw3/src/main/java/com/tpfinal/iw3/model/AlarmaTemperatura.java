package com.tpfinal.iw3.model;

import java.time.LocalDateTime;

import com.tpfinal.iw3.auth.model.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "alarmas_temperatura")
@Getter
@Setter
@NoArgsConstructor
public class AlarmaTemperatura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "orden_id", nullable = false)
    private Orden orden;

    @Column(name = "temperatura_registrada", nullable = false)
    private Double temperaturaRegistrada;

    @Column(name = "umbral_aplicado", nullable = false)
    private Double umbralAplicado;

    @Column(name = "fecha_deteccion", nullable = false)
    private LocalDateTime fechaDeteccion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aceptada_por_id")
    private User aceptadaPor;

    @Column(name = "fecha_aceptacion")
    private LocalDateTime fechaAceptacion;

    @Column(length = 500)
    private String observacion;
}