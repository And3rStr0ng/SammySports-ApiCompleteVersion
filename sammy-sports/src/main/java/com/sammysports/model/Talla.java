package com.sammysports.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "talla")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Talla {

    @Id                                     // PK de texto: no es AUTO_INCREMENT
    @Size(max = 10)
    @Column(name = "Etiqueta", length = 10)
    private String etiqueta;                // S, M, L, XL

    @NotNull
    @Column(name = "Orden", nullable = false)
    private Integer orden;
}
