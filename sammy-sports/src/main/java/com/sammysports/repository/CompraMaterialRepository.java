package com.sammysports.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.time.LocalDate;
import com.sammysports.model.CompraMaterial;

public interface CompraMaterialRepository extends JpaRepository<CompraMaterial, Long> {

    /** Filas [fechaCompra, totalCompra] del periodo. */
    @Query("select c.fechaCompra, c.totalCompra from CompraMaterial c where c.fechaCompra >= :desde and c.fechaCompra <= :hasta")
    List<Object[]> comprasEntre(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);
}
