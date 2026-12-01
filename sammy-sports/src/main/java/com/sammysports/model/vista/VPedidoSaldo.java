package com.sammysports.model.vista;

import java.math.BigDecimal;

import org.hibernate.annotations.Immutable;

import com.sammysports.model.enums.EstadoPedido;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

// Vista v_pedido_saldo: saldo y estado de pago por pedido (pagos anulados no cuentan)
@Entity
@Immutable                                  // solo lectura: Hibernate nunca hace INSERT/UPDATE
@Table(name = "v_pedido_saldo")
@Getter @NoArgsConstructor
public class VPedidoSaldo {

    @Id
    @Column(name = "idPedido")
    private Long idPedido;

    @Column(name = "Codigo")
    private String codigo;

    @Column(name = "idCliente")
    private Long idCliente;

    @Enumerated(EnumType.STRING)
    @Column(name = "Estado")
    private EstadoPedido estado;

    @Column(name = "Total")
    private BigDecimal total;

    @Column(name = "Abonado")
    private BigDecimal abonado;

    @Column(name = "Saldo")
    private BigDecimal saldo;

    @Column(name = "EstadoPago")
    private String estadoPago;              // PAGADO, ABONADO, PENDIENTE
}
