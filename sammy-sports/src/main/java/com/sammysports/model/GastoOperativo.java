package com.sammysports.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "gastooperativo")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class GastoOperativo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idGastoOperativo")
    private Long idGastoOperativo;

    @NotBlank @Size(max = 150)
    @Column(name = "Concepto", nullable = false, length = 150)
    private String concepto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCategoriaGasto", nullable = false)
    private CategoriaGasto categoriaGasto;

    @NotNull @Positive
    @Column(name = "Monto", nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @NotNull
    @Column(name = "FechaHoraGasto", nullable = false)
    @Builder.Default
    private LocalDateTime fechaHoraGasto = LocalDateTime.now();

    @Size(max = 255)
    @Column(name = "SoporteRuta")
    private String soporteRuta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idCierreCaja")
    private CierreCaja cierreCaja;          // se llena al cerrar el dia
}
