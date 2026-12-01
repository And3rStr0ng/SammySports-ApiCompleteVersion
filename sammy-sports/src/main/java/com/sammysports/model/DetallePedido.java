package com.sammysports.model;

import java.math.BigDecimal;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "detallepedido")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DetallePedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idDetallePedido")
    private Long idDetallePedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idPedido", nullable = false)
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idProducto")
    private Producto producto;              // null si es un item a medida

    @NotBlank @Size(max = 200)
    @Column(name = "Descripcion", nullable = false, length = 200)
    private String descripcion;

    @NotNull @Positive
    @Column(name = "Cantidad", nullable = false)
    private Integer cantidad;

    @NotNull @PositiveOrZero
    @Column(name = "PrecioUnitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitario;

    // Columna GENERADA por MySQL (Cantidad * PrecioUnitario): solo lectura
    @Column(name = "Subtotal", insertable = false, updatable = false)
    private BigDecimal subtotal;
}
