package com.sammysports.model;

import java.math.BigDecimal;

import com.sammysports.model.enums.EstadoActivo;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "empleados")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Empleado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idEmpleado")
    private Long idEmpleado;

    @NotBlank @Size(max = 20)
    @Column(name = "Codigo", nullable = false, unique = true, length = 20)
    private String codigo;                  // p. ej. SS-042

    @Size(max = 30)
    @Column(name = "Documento", unique = true, length = 30)
    private String documento;

    @NotBlank @Size(max = 80)
    @Column(name = "Nombre", nullable = false, length = 80)
    private String nombre;

    @NotBlank @Size(max = 80)
    @Column(name = "Apellido", nullable = false, length = 80)
    private String apellido;

    @Size(max = 20)
    @Column(name = "Telefono", length = 20)
    private String telefono;

    @NotBlank @Size(max = 60)
    @Column(name = "Operacion", nullable = false, length = 60)
    private String operacion;               // Corte, Costura, Ensamblaje...

    @NotNull @PositiveOrZero
    @Column(name = "TarifaUnitaria", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal tarifaUnitaria = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "Estado", nullable = false)
    @Builder.Default
    private EstadoActivo estado = EstadoActivo.ACTIVO;
}
