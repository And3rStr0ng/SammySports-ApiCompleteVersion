package com.sammysports.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sammysports.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByRol(com.sammysports.model.enums.Rol rol);
}
