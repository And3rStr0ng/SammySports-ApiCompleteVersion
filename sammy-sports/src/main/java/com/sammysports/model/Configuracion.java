package com.sammysports.model;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

// Configuracion de la empresa (pantalla configuracionAdmin): pares clave/valor
@Entity
@Table(name = "configuracion")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Configuracion {

    @Id                                     // PK de texto
    @NotBlank @Size(max = 60)
    @Column(name = "Clave", length = 60)
    private String clave;

    @Size(max = 500)
    @Column(name = "Valor", length = 500)
    private String valor;

    @Column(name = "ActualizadoEn", insertable = false, updatable = false)
    private LocalDateTime actualizadoEn;
}
