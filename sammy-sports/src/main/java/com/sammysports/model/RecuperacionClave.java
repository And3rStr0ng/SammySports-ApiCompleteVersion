package com.sammysports.model;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "recuperacionclave")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RecuperacionClave {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idRecuperacion")
    private Long idRecuperacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;

    @Column(name = "CodigoHash", nullable = false)
    private String codigoHash;              // hash del codigo de 6 digitos, no el codigo

    @Column(name = "ExpiraEn", nullable = false)
    private LocalDateTime expiraEn;

    @Column(name = "UsadoEn")
    private LocalDateTime usadoEn;

    @Column(name = "Intentos", nullable = false)
    @Builder.Default
    private Integer intentos = 0;

    @Column(name = "ResetTokenHash")
    private String resetTokenHash;          // se llena tras POST /auth/verify-code

    @Column(name = "ResetExpiraEn")
    private LocalDateTime resetExpiraEn;

    @Column(name = "CreadoEn", insertable = false, updatable = false)
    private LocalDateTime creadoEn;
}
