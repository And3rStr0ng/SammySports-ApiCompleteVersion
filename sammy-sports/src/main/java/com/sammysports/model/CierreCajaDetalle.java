package com.sammysports.model;

import java.math.BigDecimal;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

// Arqueo por medio de pago (Efectivo, Nequi, Daviplata, Bancolombia)
@Entity
@Table(name = "cierrecajadetalle")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CierreCajaDetalle {

    @EmbeddedId
    @Builder.Default
    private CierreCajaDetalleId id = new CierreCajaDetalleId();

    @MapsId("idCierreCaja")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCierreCaja")
    private CierreCaja cierreCaja;

    @MapsId("idMetodoPago")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idMetodoPago")
    private MetodoPago metodoPago;

    @NotNull
    @Column(name = "Registrado", nullable = false, precision = 12, scale = 2)
    private BigDecimal registrado;

    @NotNull
    @Column(name = "Fisico", nullable = false, precision = 12, scale = 2)
    private BigDecimal fisico;

    // Columna GENERADA por MySQL (Fisico - Registrado): solo lectura
    @Column(name = "Diferencia", insertable = false, updatable = false)
    private BigDecimal diferencia;
}
