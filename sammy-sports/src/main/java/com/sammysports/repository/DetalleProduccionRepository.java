package com.sammysports.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sammysports.model.DetalleProduccion;

public interface DetalleProduccionRepository extends JpaRepository<DetalleProduccion, Long> {

    /** Producción aún sin pagar (sin comprobante): idEmpleado, unidades, importe. */
    @Query("select d.empleado.idEmpleado, sum(d.cantidadElaborada), sum(d.cantidadElaborada * d.tarifaUnitaria) "
            + "from DetalleProduccion d where d.comprobantePago is null group by d.empleado.idEmpleado")
    List<Object[]> pendientesPorEmpleado();

    @Query("select d from DetalleProduccion d where d.empleado.idEmpleado = :id and d.comprobantePago is null "
            + "order by d.fechaTrabajo, d.idDetalleProduccion")
    List<DetalleProduccion> pendientesDe(@Param("id") Long idEmpleado);
}
