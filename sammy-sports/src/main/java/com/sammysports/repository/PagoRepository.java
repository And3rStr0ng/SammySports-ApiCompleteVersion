package com.sammysports.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sammysports.model.Pago;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    /** Suma de pagos NO anulados de un pedido (null si no hay ninguno). */
    @Query("select sum(p.monto) from Pago p where p.pedido.idPedido = :id and p.anulado = false")
    BigDecimal sumaAbonado(@Param("id") Long id);

    /** Filas [idPedido, suma] de todos los pedidos con pagos vigentes. */
    @Query("select p.pedido.idPedido, sum(p.monto) from Pago p where p.anulado = false group by p.pedido.idPedido")
    List<Object[]> sumasPorPedido();

    List<Pago> findByPedido_IdPedidoOrderByIdPagoDesc(Long idPedido);

    /** Filas [fechaHoraPago, monto] de los pagos vigentes (no anulados) del periodo. */
    @Query("select p.fechaHoraPago, p.monto from Pago p where p.anulado = false "
            + "and p.fechaHoraPago >= :desde and p.fechaHoraPago < :hasta")
    List<Object[]> ingresosEntre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
