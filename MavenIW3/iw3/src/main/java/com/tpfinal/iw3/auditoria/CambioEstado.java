package com.tpfinal.iw3.auditoria;

import java.time.LocalDateTime;

import com.tpfinal.iw3.model.EstadoOrden;
import com.tpfinal.iw3.model.Orden;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
    name = "historial_estados_orden",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_orden_estado_nuevo",
        columnNames = {
            "orden_id",
            "estado_nuevo"
        }
    )
)
@Getter
@NoArgsConstructor
public class CambioEstado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "orden_id",
        nullable = false
    )
    private Orden orden;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior")
    private EstadoOrden anterior;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "estado_nuevo",
        nullable = false
    )
    private EstadoOrden nuevo;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(length = 100)
    private String usuario;

    @Column(
        nullable = false,
        length = 20
    )
    private String proceso;

    @Column(length = 500)
    private String observacion;

    public CambioEstado(
            Orden orden,
            EstadoOrden anterior,
            String usuario,
            String proceso,
            String observacion) {

        this.orden = orden;
        this.anterior = anterior;
        this.nuevo = orden.getEstado();
        this.fecha = LocalDateTime.now();
        this.usuario = usuario;
        this.proceso = proceso;
        this.observacion = observacion;
    }
}