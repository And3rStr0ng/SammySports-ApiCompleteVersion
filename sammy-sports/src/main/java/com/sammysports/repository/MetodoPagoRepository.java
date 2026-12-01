package com.sammysports.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sammysports.model.MetodoPago;

public interface MetodoPagoRepository extends JpaRepository<MetodoPago, Long> {

    Optional<MetodoPago> findByNombreMetodoIgnoreCase(String nombre);

    List<MetodoPago> findByActivoTrueOrderByIdMetodoPagoAsc();
}
