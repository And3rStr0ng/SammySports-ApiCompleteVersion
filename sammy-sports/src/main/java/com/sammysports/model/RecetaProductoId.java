package com.sammysports.model;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

// Clave compuesta de recetaproducto: PRIMARY KEY (idProducto, idMaterial)
@Embeddable
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
public class RecetaProductoId implements Serializable {

    @Column(name = "idProducto")
    private Long idProducto;

    @Column(name = "idMaterial")
    private Long idMaterial;
}
