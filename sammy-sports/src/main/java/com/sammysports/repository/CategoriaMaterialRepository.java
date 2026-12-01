package com.sammysports.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sammysports.model.CategoriaMaterial;

public interface CategoriaMaterialRepository extends JpaRepository<CategoriaMaterial, Long> {

    Optional<CategoriaMaterial> findByNombreCategoriaIgnoreCase(String nombre);
}
