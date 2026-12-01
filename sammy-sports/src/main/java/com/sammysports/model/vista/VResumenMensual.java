package com.sammysports.model.vista;

import java.math.BigDecimal;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

// Vista v_resumen_mensual: resumen para Reportes (Mes = 'YYYY-MM')
@Entity
@Immutable
@Table(name = "v_resumen_mensual")
@Getter @NoArgsConstructor
public class VResumenMensual {

    @Id
    @Column(name = "Mes")
    private String mes;

    @Column(name = "Ingresos")
    private BigDecimal ingresos;

    @Column(name = "GastosOperativos")
    private BigDecimal gastosOperativos;

    @Column(name = "Nomina")
    private BigDecimal nomina;

    @Column(name = "ComprasMaterial")
    private BigDecimal comprasMaterial;

    @Column(name = "UtilidadNeta")
    private BigDecimal utilidadNeta;
}
