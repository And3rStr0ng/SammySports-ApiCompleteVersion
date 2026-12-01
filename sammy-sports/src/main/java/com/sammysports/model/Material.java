package com.sammysports.model;

import java.math.BigDecimal;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "materiales")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Material {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idMaterial")
    private Long idMaterial;

    @NotBlank @Size(max = 45)
    @Column(name = "Codigo", nullable = false, unique = true, length = 45)
    private String codigo;                  // FAB-001, THR-042...

    @NotBlank @Size(max = 150)
    @Column(name = "NombreMaterial", nullable = false, length = 150)
    private String nombreMaterial;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCategoriaMaterial", nullable = false)
    private CategoriaMaterial categoriaMaterial;

    @NotBlank @Size(max = 30)
    @Column(name = "Unidad", nullable = false, length = 30)
    private String unidad;                  // Yardas, Bobinas, Unidades

    @NotNull @PositiveOrZero
    @Column(name = "CostoUnitario", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal costoUnitario = BigDecimal.ZERO;

    @PositiveOrZero
    @Column(name = "StockMinimo", precision = 12, scale = 2)
    private BigDecimal stockMinimo;         // null = sin alerta

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idProveedor")
    private Proveedor proveedor;            // proveedor habitual

    @Column(name = "Activo", nullable = false)
    @Builder.Default
    private Boolean activo = true;
}
