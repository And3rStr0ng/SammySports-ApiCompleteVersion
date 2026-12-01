package com.sammysports.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "cierrecaja")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CierreCaja {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCierreCaja")
    private Long idCierreCaja;

    @NotNull
    @Column(name = "FechaCierre", nullable = false, unique = true)
    private LocalDate fechaCierre;          // un cierre por dia

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;

    @NotNull
    @Column(name = "TotalIngresosDiarios", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalIngresosDiarios;

    @NotNull
    @Column(name = "TotalGastosDiarios", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalGastosDiarios;

    @NotNull
    @Column(name = "SaldoEsperado", nullable = false, precision = 12, scale = 2)
    private BigDecimal saldoEsperado;

    @NotNull
    @Column(name = "TotalFisicoContado", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalFisicoContado;

    @NotNull
    @Column(name = "DiferenciaCuadre", nullable = false, precision = 12, scale = 2)
    private BigDecimal diferenciaCuadre;

    @NotNull
    @Column(name = "Cuadrada", nullable = false)
    private Boolean cuadrada;

    @Column(name = "Observaciones", columnDefinition = "TEXT")
    private String observaciones;

    @Column(name = "CerradoEn", insertable = false, updatable = false)
    private LocalDateTime cerradoEn;

    // Arqueo por medio de pago (ON DELETE CASCADE en la BD)
    @OneToMany(mappedBy = "cierreCaja", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<CierreCajaDetalle> detalles = new ArrayList<>();
}
