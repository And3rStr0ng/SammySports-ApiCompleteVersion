package com.sammysports.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "metodospago")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MetodoPago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idMetodoPago")
    private Long idMetodoPago;

    @NotBlank @Size(max = 50)
    @Column(name = "NombreMetodo", nullable = false, unique = true, length = 50)
    private String nombreMetodo;            // Efectivo, Nequi, Daviplata, Bancolombia

    @Column(name = "EsEfectivo", nullable = false)
    @Builder.Default
    private Boolean esEfectivo = false;

    @Column(name = "Activo", nullable = false)
    @Builder.Default
    private Boolean activo = true;
}
