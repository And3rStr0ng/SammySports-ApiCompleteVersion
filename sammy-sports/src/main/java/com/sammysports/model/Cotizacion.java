package com.sammysports.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.sammysports.model.enums.EstadoCotizacion;
import com.sammysports.model.enums.OrigenCotizacion;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "cotizacion")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Cotizacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCotizacion")
    private Long idCotizacion;

    @Size(max = 20)
    @Column(name = "Codigo", unique = true, length = 20)
    private String codigo;                  // COT-000123, lo asigna el backend tras insertar

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idCliente")
    private Cliente cliente;                // se enlaza cuando el admin la procesa

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idUsuario")
    private Usuario usuario;                // cuenta que la envio, si inicio sesion

    @NotBlank @Size(max = 150)
    @Column(name = "NombreContacto", nullable = false, length = 150)
    private String nombreContacto;

    @NotBlank @Size(max = 20)
    @Column(name = "TelefonoContacto", nullable = false, length = 20)
    private String telefonoContacto;        // E.164: +573001234567

    @Email @Size(max = 100)
    @Column(name = "CorreoContacto", length = 100)
    private String correoContacto;

    @Column(name = "Notas", columnDefinition = "TEXT")
    private String notas;

    @Size(max = 50)
    @Column(name = "CategoriaInteres", length = 50)
    private String categoriaInteres;        // solicitud general del inicio (web-home)

    @Column(name = "CantidadEstimada")
    private Integer cantidadEstimada;

    @Enumerated(EnumType.STRING)
    @Column(name = "Estado", nullable = false)
    @Builder.Default
    private EstadoCotizacion estado = EstadoCotizacion.SOLICITADA;

    @Enumerated(EnumType.STRING)
    @Column(name = "Origen", nullable = false)
    @Builder.Default
    private OrigenCotizacion origen = OrigenCotizacion.WEB_COTIZACION;

    @NotNull @PositiveOrZero
    @Column(name = "Total", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "CreadoEn", insertable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "ActualizadoEn", insertable = false, updatable = false)
    private LocalDateTime actualizadoEn;
}
