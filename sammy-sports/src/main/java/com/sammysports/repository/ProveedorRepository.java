package com.sammysports.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sammysports.model.Proveedor;

public interface ProveedorRepository extends JpaRepository<Proveedor, Long> {

    Optional<Proveedor> findFirstByNombreIgnoreCase(String nombre);
}
