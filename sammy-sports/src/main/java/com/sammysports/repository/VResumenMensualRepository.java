package com.sammysports.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.Repository;

import com.sammysports.model.vista.VResumenMensual;

public interface VResumenMensualRepository extends Repository<VResumenMensual, String> {

    List<VResumenMensual> findAllByOrderByMesDesc();

    Optional<VResumenMensual> findById(String mes);           // mes con formato 'YYYY-MM'

    long count();
}
