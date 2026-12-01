package com.sammysports.model;

import java.math.BigDecimal;

import com.sammysports.model.enums.TipoDeduccion;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "deduccionnomina")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DeduccionNomina {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idDeduccion")
    private Long idDeduccion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idComprobantePago", nullable = false)
    private ComprobantePago comprobantePago;

    @Enumerated(EnumType.STRING)
    @Column(name = "Tipo", nullable = false)
    @Builder.Default
    private TipoDeduccion tipo = TipoDeduccion.OTRO;

    @NotBlank @Size(max = 120)
    @Column(name = "Concepto", nullable = false, length = 120)
    private String concepto;

    @NotNull @Positive
    @Column(name = "Monto", nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;
}
