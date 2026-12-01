package com.sammysports.model;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "detalleproduccion")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DetalleProduccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idDetalleProduccion")
    private Long idDetalleProduccion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idEmpleado", nullable = false)
    private Empleado empleado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idPedido")
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idProducto")
    private Producto producto;

    @NotBlank @Size(max = 60)
    @Column(name = "Operacion", nullable = false, length = 60)
    private String operacion;

    @NotNull @Positive
    @Column(name = "CantidadElaborada", nullable = false)
    private Integer cantidadElaborada;

    @NotNull @PositiveOrZero
    @Column(name = "TarifaUnitaria", nullable = false, precision = 12, scale = 2)
    private BigDecimal tarifaUnitaria;      // copia de la tarifa del momento

    // Columna GENERADA por MySQL (CantidadElaborada * TarifaUnitaria): solo lectura
    @Column(name = "Subtotal", insertable = false, updatable = false)
    private BigDecimal subtotal;

    @NotNull
    @Column(name = "FechaTrabajo", nullable = false)
    private LocalDate fechaTrabajo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idComprobantePago")
    private ComprobantePago comprobantePago;  // null = aun sin pagar
}
