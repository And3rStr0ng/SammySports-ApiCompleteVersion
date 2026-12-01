package com.sammysports.model;

import java.math.BigDecimal;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "detallecompramaterial")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DetalleCompraMaterial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idDetalleCompraMaterial")
    private Long idDetalleCompraMaterial;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCompraMaterial", nullable = false)
    private CompraMaterial compraMaterial;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idMaterial", nullable = false)
    private Material material;

    @NotNull @Positive
    @Column(name = "Cantidad", nullable = false, precision = 12, scale = 2)
    private BigDecimal cantidad;

    @NotNull @PositiveOrZero
    @Column(name = "CostoUnitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal costoUnitario;

    // Columna GENERADA por MySQL (Cantidad * CostoUnitario): solo lectura
    @Column(name = "Subtotal", insertable = false, updatable = false)
    private BigDecimal subtotal;
}
