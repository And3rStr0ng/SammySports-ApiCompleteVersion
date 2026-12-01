package com.sammysports.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "productos")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idProducto")
    private Long idProducto;

    @NotBlank @Size(max = 45)
    @Column(name = "Codigo", nullable = false, unique = true, length = 45)
    private String codigo;

    @NotBlank @Size(max = 80)
    @Column(name = "Slug", nullable = false, unique = true, length = 80)
    private String slug;                    // = productId del frontend (uniforme-america)

    @NotBlank @Size(max = 150)
    @Column(name = "NombreProducto", nullable = false, length = 150)
    private String nombreProducto;

    @Column(name = "Descripcion", columnDefinition = "TEXT")
    private String descripcion;

    @NotNull @PositiveOrZero
    @Column(name = "PrecioUnitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCategoria", nullable = false)
    private Categoria categoria;

    @Column(name = "Disponible", nullable = false)
    @Builder.Default
    private Boolean disponible = true;      // "En Stock" / "Sin Stock"

    @Column(name = "Activo", nullable = false)
    @Builder.Default
    private Boolean activo = true;          // false = oculto (no se borra)

    @Column(name = "CreadoEn", insertable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "ActualizadoEn", insertable = false, updatable = false)
    private LocalDateTime actualizadoEn;
}
