package com.sammysports.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.Repository;

import com.sammysports.model.vista.VStockMaterial;

public interface VStockMaterialRepository extends Repository<VStockMaterial, Long> {

    List<VStockMaterial> findAll();

    Optional<VStockMaterial> findById(Long idMaterial);

    List<VStockMaterial> findByEstado(String estado);         // "CRITICO" para alertas

    long count();
}
