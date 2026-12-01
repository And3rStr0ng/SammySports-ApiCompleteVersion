package com.sammysports.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.sammysports.model.Talla;

public interface TallaRepository extends JpaRepository<Talla, String> {
}
