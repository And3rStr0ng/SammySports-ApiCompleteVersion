package com.sammysports.model;

import com.sammysports.model.enums.Posicion;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "integrantepedido")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class IntegrantePedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idIntegrante")
    private Long idIntegrante;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idPedido", nullable = false)
    private Pedido pedido;

    @Column(name = "Orden", nullable = false)
    @Builder.Default
    private Integer orden = 1;

    @NotBlank @Size(max = 150)
    @Column(name = "NombreJugador", nullable = false, length = 150)
    private String nombreJugador;

    @Size(max = 4)
    @Column(name = "NumeroElegido", length = 4)
    private String numeroElegido;           // texto: admite "00"

    @Size(max = 10)
    @Column(name = "TallaCamiseta", nullable = false, length = 10)
    @Builder.Default
    private String tallaCamiseta = "M";     // FK a talla.Etiqueta

    @Size(max = 10)
    @Column(name = "TallaPantalon", nullable = false, length = 10)
    @Builder.Default
    private String tallaPantalon = "M";     // FK a talla.Etiqueta

    @Enumerated(EnumType.STRING)
    @Column(name = "Posicion", nullable = false)
    @Builder.Default
    private Posicion posicion = Posicion.CAMPO;

    @Size(max = 255)
    @Column(name = "Observaciones")
    private String observaciones;
}
