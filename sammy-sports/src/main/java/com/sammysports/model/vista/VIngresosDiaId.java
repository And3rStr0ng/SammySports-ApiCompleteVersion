package com.sammysports.model.vista;

import java.io.Serializable;
import java.time.LocalDate;

import lombok.*;

// Clave de la vista v_ingresos_dia: una fila por (Fecha, idMetodoPago)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
public class VIngresosDiaId implements Serializable {

    private LocalDate fecha;
    private Long idMetodoPago;
}
