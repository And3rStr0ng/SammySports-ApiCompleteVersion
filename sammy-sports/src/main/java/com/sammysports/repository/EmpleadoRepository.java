package com.sammysports.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sammysports.model.Empleado;

public interface EmpleadoRepository extends JpaRepository<Empleado, Long> {

    boolean existsByCodigo(String codigo);
}
