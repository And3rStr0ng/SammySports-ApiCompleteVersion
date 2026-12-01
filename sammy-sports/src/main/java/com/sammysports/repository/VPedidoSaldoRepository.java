package com.sammysports.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.Repository;

import com.sammysports.model.vista.VPedidoSaldo;

// Repository (no JpaRepository): solo expone lecturas, no save/delete
public interface VPedidoSaldoRepository extends Repository<VPedidoSaldo, Long> {

    List<VPedidoSaldo> findAll();

    Optional<VPedidoSaldo> findById(Long idPedido);

    Optional<VPedidoSaldo> findByCodigo(String codigo);

    List<VPedidoSaldo> findByEstadoPago(String estadoPago);   // PAGADO, ABONADO, PENDIENTE

    long count();
}
