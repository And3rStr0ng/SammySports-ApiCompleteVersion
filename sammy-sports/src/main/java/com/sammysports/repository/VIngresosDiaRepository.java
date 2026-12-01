package com.sammysports.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.repository.Repository;

import com.sammysports.model.vista.VIngresosDia;
import com.sammysports.model.vista.VIngresosDiaId;

public interface VIngresosDiaRepository extends Repository<VIngresosDia, VIngresosDiaId> {

    List<VIngresosDia> findAll();

    List<VIngresosDia> findByFecha(LocalDate fecha);          // para el cierre de caja del dia

    long count();
}
