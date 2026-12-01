package com.sammysports.model;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

// Clave compuesta de cierrecajadetalle: PRIMARY KEY (idCierreCaja, idMetodoPago)
@Embeddable
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
public class CierreCajaDetalleId implements Serializable {

    @Column(name = "idCierreCaja")
    private Long idCierreCaja;

    @Column(name = "idMetodoPago")
    private Long idMetodoPago;
}
