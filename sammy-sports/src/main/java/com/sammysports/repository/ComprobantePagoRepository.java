package com.sammysports.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.time.LocalDate;
import com.sammysports.model.ComprobantePago;

public interface ComprobantePagoRepository extends JpaRepository<ComprobantePago, Long> {

    /** Filas [fechaPago, totalIngreso]: nomina devengada del periodo. */
    @Query("select c.fechaPago, c.totalIngreso from ComprobantePago c where c.fechaPago >= :desde and c.fechaPago <= :hasta")
    List<Object[]> nominaEntre(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);
}
