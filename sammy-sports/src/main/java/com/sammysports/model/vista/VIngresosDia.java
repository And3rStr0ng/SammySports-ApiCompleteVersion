package com.sammysports.model.vista;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

// Vista v_ingresos_dia: ingresos por dia y medio de pago (alimenta el cierre de caja)
@Entity
@Immutable
@Table(name = "v_ingresos_dia")
@IdClass(VIngresosDiaId.class)
@Getter @NoArgsConstructor
public class VIngresosDia {

    @Id
    @Column(name = "Fecha")
    private LocalDate fecha;

    @Id
    @Column(name = "idMetodoPago")
    private Long idMetodoPago;

    @Column(name = "NombreMetodo")
    private String nombreMetodo;

    @Column(name = "Total")
    private BigDecimal total;

    @Column(name = "NumPagos")
    private Long numPagos;
}
