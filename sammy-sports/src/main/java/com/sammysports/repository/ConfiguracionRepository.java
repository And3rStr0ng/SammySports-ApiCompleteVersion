package com.sammysports.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.sammysports.model.Configuracion;

public interface ConfiguracionRepository extends JpaRepository<Configuracion, String> {
}
