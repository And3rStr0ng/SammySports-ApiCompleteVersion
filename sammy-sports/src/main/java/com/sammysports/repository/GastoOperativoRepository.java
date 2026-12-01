package com.sammysports.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sammysports.model.GastoOperativo;

public interface GastoOperativoRepository extends JpaRepository<GastoOperativo, Long> {

    @Query("select g from GastoOperativo g join fetch g.categoriaGasto "
            + "where g.fechaHoraGasto >= :desde and g.fechaHoraGasto < :hasta "
            + "order by g.fechaHoraGasto desc, g.idGastoOperativo desc")
    List<GastoOperativo> entre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
