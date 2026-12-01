package com.sammysports.model;

import java.math.BigDecimal;

import com.sammysports.model.enums.Genero;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tallaje")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Tallaje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idTallaje")
    private Long idTallaje;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "Etiqueta", nullable = false)
    private Talla talla;

    @Enumerated(EnumType.STRING)
    @Column(name = "Genero", nullable = false)
    private Genero genero;

    @Column(name = "Pecho_cm", precision = 5, scale = 1)
    private BigDecimal pechoCm;

    @Column(name = "Altura_cm", precision = 5, scale = 1)
    private BigDecimal alturaCm;

    @Column(name = "Cintura_cm", precision = 5, scale = 1)
    private BigDecimal cinturaCm;

    @Column(name = "Cadera_cm", precision = 5, scale = 1)
    private BigDecimal caderaCm;

    @Column(name = "TiroEntrePierna_cm", precision = 5, scale = 1)
    private BigDecimal tiroEntrePiernaCm;
}
