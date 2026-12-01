package com.sammysports.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.sammysports.model.CierreCajaDetalle;
import com.sammysports.model.CierreCajaDetalleId;

public interface CierreCajaDetalleRepository extends JpaRepository<CierreCajaDetalle, CierreCajaDetalleId> {
}
