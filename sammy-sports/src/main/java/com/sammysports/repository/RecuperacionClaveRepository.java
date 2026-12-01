package com.sammysports.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sammysports.model.RecuperacionClave;

public interface RecuperacionClaveRepository extends JpaRepository<RecuperacionClave, Long> {

    /** Ultimo codigo sin terminar de un usuario (para verificar el codigo de 6 digitos). */
    Optional<RecuperacionClave> findFirstByUsuario_IdUsuarioAndUsadoEnIsNullOrderByIdRecuperacionDesc(Long idUsuario);

    /** Ultimo codigo ya verificado (con resetToken) que aun no se uso para cambiar la clave. */
    Optional<RecuperacionClave> findFirstByUsuario_IdUsuarioAndUsadoEnIsNullAndResetTokenHashIsNotNullOrderByIdRecuperacionDesc(Long idUsuario);

    /** Al pedir un codigo nuevo, los anteriores dejan de servir. */
    @Modifying
    @Query("update RecuperacionClave r set r.expiraEn = :ahora "
            + "where r.usuario.idUsuario = :id and r.usadoEn is null and r.expiraEn > :ahora")
    int invalidarPendientes(@Param("id") Long id, @Param("ahora") LocalDateTime ahora);
}
