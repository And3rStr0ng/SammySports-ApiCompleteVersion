package com.sammysports.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.sammysports.model.RecetaProducto;
import com.sammysports.model.RecetaProductoId;

public interface RecetaProductoRepository extends JpaRepository<RecetaProducto, RecetaProductoId> {
}
