package com.sammysports.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sammysports.model.AdelantoNomina;

public interface AdelantoNominaRepository extends JpaRepository<AdelantoNomina, Long> {

    /** Adelantos aprobados que aún no se han descontado: idEmpleado, total, cantidad. */
    @Query("select a.empleado.idEmpleado, sum(a.monto), count(a) from AdelantoNomina a "
            + "where a.comprobantePago is null and a.estado = com.sammysports.model.enums.EstadoAdelanto.APROBADO "
            + "group by a.empleado.idEmpleado")
    List<Object[]> pendientesPorEmpleado();

    @Query("select a from AdelantoNomina a where a.empleado.idEmpleado = :id and a.comprobantePago is null "
            + "and a.estado = com.sammysports.model.enums.EstadoAdelanto.APROBADO "
            + "order by a.fechaSolicitud, a.idAdelantoNomina")
    List<AdelantoNomina> pendientesDe(@Param("id") Long idEmpleado);
}
