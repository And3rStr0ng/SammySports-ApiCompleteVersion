package com.sammysports.model.vista;

import java.math.BigDecimal;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

// Vista v_stock_material: stock actual (SUM de movimientos) y alerta CRITICO/ADECUADO
@Entity
@Immutable
@Table(name = "v_stock_material")
@Getter @NoArgsConstructor
public class VStockMaterial {

    @Id
    @Column(name = "idMaterial")
    private Long idMaterial;

    @Column(name = "Codigo")
    private String codigo;

    @Column(name = "NombreMaterial")
    private String nombreMaterial;

    @Column(name = "Unidad")
    private String unidad;

    @Column(name = "CostoUnitario")
    private BigDecimal costoUnitario;

    @Column(name = "StockMinimo")
    private BigDecimal stockMinimo;

    @Column(name = "Stock")
    private BigDecimal stock;

    @Column(name = "Estado")
    private String estado;                  // CRITICO o ADECUADO
}
