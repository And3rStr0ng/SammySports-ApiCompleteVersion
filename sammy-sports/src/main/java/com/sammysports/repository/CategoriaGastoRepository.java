package com.sammysports.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sammysports.model.CategoriaGasto;

public interface CategoriaGastoRepository extends JpaRepository<CategoriaGasto, Long> {

    Optional<CategoriaGasto> findByNombreCategoriaIgnoreCase(String nombre);

    List<CategoriaGasto> findAllByOrderByNombreCategoriaAsc();
}
