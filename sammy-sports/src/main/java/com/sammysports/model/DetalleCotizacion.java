package com.sammysports.model;

import java.math.BigDecimal;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "detallecotizacion")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DetalleCotizacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idDetalleCotizacion")
    private Long idDetalleCotizacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCotizacion", nullable = false)
    private Cotizacion cotizacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idProducto", nullable = false)
    private Producto producto;

    @NotBlank @Size(max = 150)
    @Column(name = "NombreProducto", nullable = false, length = 150)
    private String nombreProducto;          // copia del nombre al cotizar

    @Size(max = 10)
    @Column(name = "Talla", length = 10)
    private String talla;                   // FK a talla.Etiqueta (S, M, L, XL)

    @NotNull @Min(1) @Max(99)
    @Column(name = "Cantidad", nullable = false)
    private Integer cantidad;

    @NotNull @PositiveOrZero
    @Column(name = "PrecioUnitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitario;      // copia del precio; el admin puede ajustarlo

    // Columna GENERADA por MySQL (Cantidad * PrecioUnitario): solo lectura
    @Column(name = "Subtotal", insertable = false, updatable = false)
    private BigDecimal subtotal;
}
