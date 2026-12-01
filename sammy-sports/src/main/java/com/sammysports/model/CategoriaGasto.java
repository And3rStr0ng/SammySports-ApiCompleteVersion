package com.sammysports.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "categoriagasto")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CategoriaGasto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCategoriaGasto")
    private Long idCategoriaGasto;

    @NotBlank @Size(max = 60)
    @Column(name = "NombreCategoria", nullable = false, unique = true, length = 60)
    private String nombreCategoria;
}
