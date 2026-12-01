package com.sammysports.model;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "comprobantepago")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ComprobantePago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idComprobantePago")
    private Long idComprobantePago;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idEmpleado", nullable = false)
    private Empleado empleado;

    @NotNull
    @Column(name = "FechaInicio", nullable = false)
    private LocalDate fechaInicio;

    @NotNull
    @Column(name = "FechaFin", nullable = false)
    private LocalDate fechaFin;

    @NotNull
    @Column(name = "TotalIngreso", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalIngreso;

    @NotNull
    @Column(name = "TotalDeducciones", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal totalDeducciones = BigDecimal.ZERO;

    @NotNull                                // CHECK: NetoPago = TotalIngreso - TotalDeducciones
    @Column(name = "NetoPago", nullable = false, precision = 12, scale = 2)
    private BigDecimal netoPago;

    @NotNull
    @Column(name = "FechaPago", nullable = false)
    private LocalDate fechaPago;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;
}
