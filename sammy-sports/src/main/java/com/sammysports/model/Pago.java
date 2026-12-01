package com.sammysports.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

// Abonos. Nunca se borran: se anulan con motivo.
@Entity
@Table(name = "pago")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idPago")
    private Long idPago;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idPedido", nullable = false)
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idMetodoPago", nullable = false)
    private MetodoPago metodoPago;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;                // quien registro el cobro

    @NotNull @Positive
    @Column(name = "Monto", nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @NotNull
    @Column(name = "FechaHoraPago", nullable = false)
    @Builder.Default
    private LocalDateTime fechaHoraPago = LocalDateTime.now();

    @Size(max = 100)
    @Column(name = "Referencia", length = 100)
    private String referencia;              // numero de transferencia, etc.

    @Column(name = "Anulado", nullable = false)
    @Builder.Default
    private Boolean anulado = false;

    @Size(max = 255)
    @Column(name = "MotivoAnulacion")
    private String motivoAnulacion;         // obligatorio si Anulado = true (CHECK)

    @Column(name = "AnuladoEn")
    private LocalDateTime anuladoEn;
}
