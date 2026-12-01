package com.sammysports.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sammysports.model.Material;
import com.sammysports.model.MovimientoMaterial;
import com.sammysports.model.enums.TipoMovimiento;

public interface MovimientoMaterialRepository extends JpaRepository<MovimientoMaterial, Long> {

    /** Filas [idMaterial, stock actual] (el stock es la suma de todos los movimientos). */
    @Query("select mv.material.idMaterial, sum(mv.cantidad) from MovimientoMaterial mv group by mv.material.idMaterial")
    List<Object[]> stockPorMaterial();

    @Query("select coalesce(sum(mv.cantidad), 0) from MovimientoMaterial mv where mv.material = :material")
    BigDecimal stockDe(@Param("material") Material material);

    @Query("select mv from MovimientoMaterial mv join fetch mv.material left join fetch mv.pedido "
            + "where mv.tipo = :tipo and mv.fechaHora >= :desde and mv.fechaHora < :hasta "
            + "order by mv.fechaHora desc, mv.idMovimiento desc")
    List<MovimientoMaterial> entre(@Param("tipo") TipoMovimiento tipo, @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta);
}
