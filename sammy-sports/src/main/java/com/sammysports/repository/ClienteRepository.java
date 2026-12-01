package com.sammysports.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sammysports.model.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    Optional<Cliente> findFirstByNombreIgnoreCaseOrderByIdClienteAsc(String nombre);
}
