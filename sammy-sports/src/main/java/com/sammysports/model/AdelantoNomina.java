package com.sammysports.model;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.sammysports.model.enums.EstadoAdelanto;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "adelantonomina")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AdelantoNomina {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idAdelantoNomina")
    private Long idAdelantoNomina;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idEmpleado", nullable = false)
    private Empleado empleado;

    @NotNull @Positive
    @Column(name = "Monto", nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @NotNull
    @Column(name = "FechaSolicitud", nullable = false)
    private LocalDate fechaSolicitud;

    @Enumerated(EnumType.STRING)
    @Column(name = "Estado", nullable = false)
    @Builder.Default
    private EstadoAdelanto estado = EstadoAdelanto.PENDIENTE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idComprobantePago")
    private ComprobantePago comprobantePago;  // comprobante donde se descuenta
}
