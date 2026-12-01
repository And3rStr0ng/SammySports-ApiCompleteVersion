package com.sammysports.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "productoimagen")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ProductoImagen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idProductoImagen")
    private Long idProductoImagen;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idProducto", nullable = false)
    private Producto producto;

    @NotBlank @Size(max = 255)
    @Column(name = "Ruta", nullable = false)
    private String ruta;                    // p. ej. img/futbol/America/america1.png

    @Column(name = "Orden", nullable = false)
    @Builder.Default
    private Integer orden = 1;

    @Column(name = "EsPrincipal", nullable = false)
    @Builder.Default
    private Boolean esPrincipal = false;
}
