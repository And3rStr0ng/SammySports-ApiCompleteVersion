package com.sammysports.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sammysports.model.Cotizacion;

public interface CotizacionRepository extends JpaRepository<Cotizacion, Long> {

    List<Cotizacion> findAllByOrderByIdCotizacionDesc();
}
