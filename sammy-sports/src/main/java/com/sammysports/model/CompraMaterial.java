package com.sammysports.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "compramaterial")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CompraMaterial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCompraMaterial")
    private Long idCompraMaterial;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idProveedor", nullable = false)
    private Proveedor proveedor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;

    @NotNull
    @Column(name = "FechaCompra", nullable = false)
    private LocalDate fechaCompra;

    @NotNull @PositiveOrZero
    @Column(name = "TotalCompra", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalCompra;         // el backend valida = suma de subtotales

    @OneToMany(mappedBy = "compraMaterial", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<DetalleCompraMaterial> detalles = new ArrayList<>();
}
