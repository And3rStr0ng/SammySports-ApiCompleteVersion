package com.sammysports.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.sammysports.model.Empleado;
import com.sammysports.model.enums.EstadoActivo;

public interface EmpleadoRepository extends JpaRepository<Empleado, Long> {

    boolean existsByCodigo(String codigo);

    boolean existsByDocumento(String documento);

    Optional<Empleado> findByCodigo(String codigo);

    List<Empleado> findByEstadoOrderByNombreAscApellidoAsc(EstadoActivo estado);

    @Query("select e.codigo from Empleado e")
    List<String> todosLosCodigos();
}
