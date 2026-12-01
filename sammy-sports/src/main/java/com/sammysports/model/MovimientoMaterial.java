package com.sammysports.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.sammysports.model.enums.TipoMovimiento;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

// Libro de movimientos: stock = SUM(Cantidad). Entradas (+) y salidas (-).
@Entity
@Table(name = "movimientomaterial")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MovimientoMaterial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idMovimiento")
    private Long idMovimiento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idMaterial", nullable = false)
    private Material material;

    @Enumerated(EnumType.STRING)
    @Column(name = "Tipo", nullable = false)
    private TipoMovimiento tipo;

    @NotNull                                // CHECK: Cantidad <> 0
    @Column(name = "Cantidad", nullable = false, precision = 12, scale = 2)
    private BigDecimal cantidad;            // entradas (+), salidas (-)

    @Column(name = "CostoUnitario", precision = 12, scale = 2)
    private BigDecimal costoUnitario;       // costo del material en ese momento

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idDetalleCompraMaterial")
    private DetalleCompraMaterial detalleCompraMaterial;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idPedido")
    private Pedido pedido;                  // null = "uso general (sin pedido)"

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;

    @NotNull
    @Column(name = "FechaHora", nullable = false)
    @Builder.Default
    private LocalDateTime fechaHora = LocalDateTime.now();

    @Size(max = 255)
    @Column(name = "Nota")
    private String nota;
}
