package com.sammysports.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.sammysports.model.Usuario;
import com.sammysports.model.enums.EstadoActivo;
import com.sammysports.model.enums.Rol;
import com.sammysports.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Al arrancar crea (o desbloquea) la cuenta de administrador con la contrasena de
 * sammy.admin.password. Nunca pisa una contrasena real: solo actua si la cuenta no existe
 * o si todavia tiene el hash bloqueado '!' que deja database/opcional/V2__admin_inicial.sql.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInicial implements ApplicationRunner {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    @Value("${sammy.admin.email:admin@sammysports.com}")
    private String email;

    @Value("${sammy.admin.password:}")
    private String password;

    @Override
    public void run(ApplicationArguments args) {
        if (password == null || password.isBlank()) {
            log.info("Admin: define sammy.admin.password (o la variable SAMMY_ADMIN_PASSWORD) para poder iniciar sesion.");
            return;
        }
        if (password.length() < 8) {
            log.error("Admin: sammy.admin.password debe tener al menos 8 caracteres. No se creo la cuenta.");
            return;
        }
        Usuario u = usuarios.findByCorreoIgnoreCase(email).orElse(null);
        if (u == null) {
            // Si el admin cambio su correo desde Configuracion, ya existe un ADMIN: no se crea otro.
            if (usuarios.existsByRol(Rol.ADMIN)) {
                log.info("Admin: ya existe un administrador con otro correo; no se crea {}.", email);
                return;
            }
            usuarios.save(Usuario.builder()
                    .nombreCompleto("Administrador")
                    .correo(email.toLowerCase())
                    .passwordHash(encoder.encode(password))
                    .rol(Rol.ADMIN)
                    .estado(EstadoActivo.ACTIVO)
                    .build());
            log.info("Admin: cuenta {} creada.", email);
        } else if ("!".equals(u.getPasswordHash())) {
            u.setPasswordHash(encoder.encode(password));
            usuarios.save(u);
            log.info("Admin: cuenta {} desbloqueada con la contrasena configurada.", email);
        } else {
            log.info("Admin: la cuenta {} ya tiene contrasena; no se modifica.", email);
        }
    }
}
