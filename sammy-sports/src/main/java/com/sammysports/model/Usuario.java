package com.sammysports.model;

import java.time.LocalDateTime;

import com.sammysports.model.enums.EstadoActivo;
import com.sammysports.model.enums.Rol;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "usuario")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idUsuario")
    private Long idUsuario;

    @NotBlank @Size(max = 150)
    @Column(name = "NombreCompleto", nullable = false, length = 150)
    private String nombreCompleto;

    @NotBlank @Email @Size(max = 100)
    @Column(name = "Correo", nullable = false, unique = true, length = 100)
    private String correo;

    @Size(max = 20)
    @Column(name = "Telefono", length = 20)
    private String telefono;

    @NotBlank
    @Column(name = "PasswordHash", nullable = false)
    private String passwordHash;            // BCrypt, nunca texto plano

    @Enumerated(EnumType.STRING)
    @Column(name = "Rol", nullable = false)
    @Builder.Default
    private Rol rol = Rol.CLIENTE;

    @Enumerated(EnumType.STRING)
    @Column(name = "Estado", nullable = false)
    @Builder.Default
    private EstadoActivo estado = EstadoActivo.ACTIVO;

    // Los llena MySQL (DEFAULT CURRENT_TIMESTAMP): solo lectura en Java
    @Column(name = "CreadoEn", insertable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "ActualizadoEn", insertable = false, updatable = false)
    private LocalDateTime actualizadoEn;
}
