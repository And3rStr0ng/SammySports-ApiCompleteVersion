package com.sammysports.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.sammysports.model.enums.EstadoPedido;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "pedido")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idPedido")
    private Long idPedido;

    @Size(max = 20)
    @Column(name = "Codigo", unique = true, length = 20)
    private String codigo;                  // ORD-8901; id publico en /pedidos/:id

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCliente", nullable = false)
    private Cliente cliente;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idCotizacion", unique = true)
    private Cotizacion cotizacion;          // una cotizacion genera un solo pedido

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;                // admin que lo registro

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idConfeccionista")
    private Empleado confeccionista;

    @NotBlank @Size(max = 150)
    @Column(name = "Uniforme", nullable = false, length = 150)
    @Builder.Default
    private String uniforme = "Uniforme Personalizado";

    @NotNull @PositiveOrZero
    @Column(name = "Cantidad", nullable = false)
    @Builder.Default
    private Integer cantidad = 0;

    @Column(name = "NotasMedidas", columnDefinition = "TEXT")
    private String notasMedidas;

    @NotNull
    @Column(name = "FechaPedido", nullable = false)
    @Builder.Default
    private LocalDate fechaPedido = LocalDate.now();

    @Column(name = "FechaLimite")
    private LocalDate fechaLimite;          // CHECK: FechaLimite >= FechaPedido

    @Enumerated(EnumType.STRING)
    @Column(name = "Estado", nullable = false)
    @Builder.Default
    private EstadoPedido estado = EstadoPedido.ACTIVO;

    @NotNull @PositiveOrZero
    @Column(name = "Total", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal total = BigDecimal.ZERO;   // precio acordado (puede llevar descuento)

    @Column(name = "CreadoEn", insertable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "ActualizadoEn", insertable = false, updatable = false)
    private LocalDateTime actualizadoEn;

    // Lineas comerciales y planilla de jugadores (ON DELETE CASCADE en la BD)
    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<DetallePedido> detalles = new ArrayList<>();

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden ASC")
    @Builder.Default
    private List<IntegrantePedido> integrantes = new ArrayList<>();
}
