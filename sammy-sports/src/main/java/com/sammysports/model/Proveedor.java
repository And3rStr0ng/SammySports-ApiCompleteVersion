package com.sammysports.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "proveedores")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Proveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idProveedor")
    private Long idProveedor;

    @NotBlank @Size(max = 100)
    @Column(name = "Nombre", nullable = false, length = 100)
    private String nombre;

    @Size(max = 45)
    @Column(name = "Telefono", length = 45)
    private String telefono;

    @Size(max = 45)
    @Column(name = "Nit", unique = true, length = 45)
    private String nit;

    @Column(name = "Activo", nullable = false)
    @Builder.Default
    private Boolean activo = true;
}
