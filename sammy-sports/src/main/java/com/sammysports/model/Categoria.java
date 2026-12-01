package com.sammysports.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "categorias")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCategoria")
    private Long idCategoria;

    @NotBlank @Size(max = 100)
    @Column(name = "NombreCategoria", nullable = false, unique = true, length = 100)
    private String nombreCategoria;

    @NotBlank @Size(max = 50)
    @Column(name = "Slug", nullable = false, unique = true, length = 50)
    private String slug;                    // el data-categoria de catalogo.html

    @Column(name = "Activa", nullable = false)
    @Builder.Default
    private Boolean activa = true;
}
