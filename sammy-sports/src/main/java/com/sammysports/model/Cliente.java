package com.sammysports.model;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "clientes")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCliente")
    private Long idCliente;

    // Un cliente puede existir SIN cuenta (el admin lo crea desde WhatsApp)
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idUsuario", unique = true)
    private Usuario usuario;

    @Size(max = 30)
    @Column(name = "Documento", unique = true, length = 30)
    private String documento;

    @NotBlank @Size(max = 150)
    @Column(name = "Nombre", nullable = false, length = 150)
    private String nombre;

    @Size(max = 20)
    @Column(name = "Telefono", length = 20)
    private String telefono;                // formato E.164: +573001234567

    @Email @Size(max = 100)
    @Column(name = "Correo", length = 100)
    private String correo;

    @Size(max = 255)
    @Column(name = "Direccion")
    private String direccion;

    @Column(name = "CreadoEn", insertable = false, updatable = false)
    private LocalDateTime creadoEn;
}
