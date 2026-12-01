package com.sammysports.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sammysports.model.Pedido;
import com.sammysports.model.enums.EstadoPedido;

import jakarta.persistence.LockModeType;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    Optional<Pedido> findByCodigo(String codigo);

    /** Bloquea la fila mientras dura la transaccion (evita dos abonos simultaneos). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.codigo = :codigo")
    Optional<Pedido> bloquearPorCodigo(@Param("codigo") String codigo);

    /** Listado del panel: trae cliente y confeccionista en una sola consulta. */
    @Query("select p from Pedido p join fetch p.cliente left join fetch p.confeccionista "
            + "where p.estado <> :excluido order by p.idPedido desc")
    List<Pedido> listarExcepto(@Param("excluido") EstadoPedido excluido);
}
