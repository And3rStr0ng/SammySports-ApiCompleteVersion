package com.sammysports.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "categoriasmaterial")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CategoriaMaterial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCategoriaMaterial")
    private Long idCategoriaMaterial;

    @NotBlank @Size(max = 100)
    @Column(name = "NombreCategoria", nullable = false, unique = true, length = 100)
    private String nombreCategoria;         // Tela, Hilo, Herrajes
}
