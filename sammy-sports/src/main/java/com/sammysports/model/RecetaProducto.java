package com.sammysports.model;

import java.math.BigDecimal;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

// Receta: cuanto material lleva cada producto
@Entity
@Table(name = "recetaproducto")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RecetaProducto {

    @EmbeddedId
    @Builder.Default
    private RecetaProductoId id = new RecetaProductoId();

    @MapsId("idProducto")                   // reutiliza la columna idProducto de la clave
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idProducto")
    private Producto producto;

    @MapsId("idMaterial")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idMaterial")
    private Material material;

    @NotNull @Positive
    @Column(name = "CantidadNecesaria", nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidadNecesaria;
}
