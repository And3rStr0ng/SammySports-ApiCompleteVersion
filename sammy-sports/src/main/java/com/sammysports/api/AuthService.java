package com.sammysports.api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sammysports.model.Cliente;
import com.sammysports.model.RecuperacionClave;
import com.sammysports.model.Usuario;
import com.sammysports.model.enums.EstadoActivo;
import com.sammysports.model.enums.Rol;
import com.sammysports.repository.ClienteRepository;
import com.sammysports.repository.RecuperacionClaveRepository;
import com.sammysports.repository.UsuarioRepository;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Registro, login y recuperacion de contrasena (flujo de 3 pasos del contrato). */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern TELEFONO = Pattern.compile("^\\+\\d{10,15}$");
    private static final Duration VENTANA_LOGIN = Duration.ofMinutes(15);
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final int MAX_INTENTOS_CODIGO = 5;

    private final UsuarioRepository usuarios;
    private final ClienteRepository clientes;
    private final RecuperacionClaveRepository recuperaciones;
    private final PasswordEncoder encoder;
    private final LimitadorIntentos limitador;

    /** Solo desarrollo: devuelve el codigo en la respuesta (no hay servidor de correo). */
    @Value("${sammy.auth.dev-codes:false}")
    private boolean devCodes;

    private String hashDeRelleno;

    @PostConstruct
    void iniciar() {
        // Para que login tarde parecido exista o no el correo (no revelar cuentas)
        hashDeRelleno = encoder.encode("sammy-hash-de-relleno");
    }

    public Map<String, Object> usuarioJson(Usuario u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getIdUsuario());
        m.put("name", u.getNombreCompleto());
        m.put("email", u.getCorreo());
        m.put("phone", u.getTelefono());
        m.put("role", u.getRol() == Rol.ADMIN ? "admin" : "customer");
        return m;
    }

    // ------------------------------------------------------------------ registro
    @Transactional
    public Usuario registrar(Map<String, Object> b) {
        Map<String, String> err = new LinkedHashMap<>();
        String name = Entradas.texto(b.get("name"));
        String email = Entradas.texto(b.get("email"));
        String phone = Entradas.texto(b.get("phone"));
        Object pw = b.get("password");
        String password = (pw instanceof String s) ? s : null;

        if (name == null || name.length() < 2) {
            err.put("name", "Escribe tu nombre.");
        } else if (name.length() > 150) {
            err.put("name", "Máximo 150 caracteres.");
        }
        if (email == null || email.length() > 100 || !EMAIL.matcher(email).matches()) {
            err.put("email", "Escribe un correo válido.");
        }
        if (phone == null || !TELEFONO.matcher(phone).matches()) {
            err.put("phone", "Usa el formato +573001234567.");
        }
        validarClave(password, err);
        if (!err.isEmpty()) {
            throw ApiException.invalido(err);
        }

        String correo = email.toLowerCase();
        if (usuarios.existsByCorreoIgnoreCase(correo)) {
            Map<String, String> e = new LinkedHashMap<>();
            e.put("email", "Correo ya registrado.");
            throw new ApiException(HttpStatus.CONFLICT, "Ese correo ya está registrado.", "EMAIL_EXISTS", e);
        }
        Usuario u = usuarios.save(Usuario.builder()
                .nombreCompleto(name)
                .correo(correo)
                .telefono(phone)
                .passwordHash(encoder.encode(password))
                .rol(Rol.CLIENTE)
                .estado(EstadoActivo.ACTIVO)
                .build());
        clientes.save(Cliente.builder().usuario(u).nombre(name).telefono(phone).correo(correo).build());
        return u;
    }

    private void validarClave(String password, Map<String, String> err) {
        if (password == null || password.length() < 8) {
            err.put("password", "Mínimo 8 caracteres.");
        } else if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            err.put("password", "Máximo 72 caracteres."); // limite de BCrypt
        }
    }

    // --------------------------------------------------------------------- login
    @Transactional(readOnly = true)
    public Usuario autenticar(String email, String password, String ip) {
        String correo = (email == null) ? "" : email.trim().toLowerCase();
        String clave = "login:" + correo + "|" + ip;
        if (limitador.excede(clave, 5, VENTANA_LOGIN)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos. Espera unos minutos e inténtalo de nuevo.", "RATE_LIMIT", null);
        }
        Usuario u = correo.isEmpty() ? null : usuarios.findByCorreoIgnoreCase(correo).orElse(null);
        String hash = (u != null) ? u.getPasswordHash() : hashDeRelleno;
        boolean coincide = password != null && encoder.matches(password, hash);
        boolean ok = coincide && u != null && u.getEstado() == EstadoActivo.ACTIVO;
        if (!ok) {
            limitador.registrar(clave, VENTANA_LOGIN);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos.", "BAD_CREDENTIALS", null);
        }
        limitador.reiniciar(clave);
        return u;
    }

    @Transactional(readOnly = true)
    public Usuario usuarioActual(Long id) {
        if (id == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Inicia sesión para continuar.", "UNAUTHENTICATED", null);
        }
        return usuarios.findById(id)
                .filter(u -> u.getEstado() == EstadoActivo.ACTIVO)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED,
                        "Tu sesión ya no es válida. Inicia sesión de nuevo.", "SESSION_INVALID", null));
    }

    // ------------------------------------------------- recuperar: paso 1 (pedir codigo)
    /** Devuelve el codigo solo si sammy.auth.dev-codes=true (desarrollo); si no, null. */
    @Transactional
    public String solicitarCodigo(String email, String ip) {
        String correo = (email == null) ? "" : email.trim().toLowerCase();
        if (limitador.excede("forgot:" + correo, 5, Duration.ofHours(1))
                || limitador.excede("forgot-ip:" + ip, 20, Duration.ofHours(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos. Espera un momento e inténtalo de nuevo.", "RATE_LIMIT", null);
        }
        // Se cuenta SIEMPRE (exista o no el correo) para no revelar cuentas
        limitador.registrar("forgot:" + correo, Duration.ofHours(1));
        limitador.registrar("forgot-ip:" + ip, Duration.ofHours(1));

        Usuario u = correo.isEmpty() ? null : usuarios.findByCorreoIgnoreCase(correo).orElse(null);
        if (u == null || u.getEstado() != EstadoActivo.ACTIVO) {
            return null;
        }
        LocalDateTime ahora = LocalDateTime.now();
        recuperaciones.invalidarPendientes(u.getIdUsuario(), ahora);

        String codigo = String.format("%06d", ALEATORIO.nextInt(1_000_000));
        recuperaciones.save(RecuperacionClave.builder()
                .usuario(u)
                .codigoHash(encoder.encode(codigo))
                .expiraEn(ahora.plusMinutes(10))
                .build());
        if (devCodes) {
            log.warn("[SOLO DESARROLLO] Codigo de recuperacion para {}: {}", correo, codigo);
            return codigo;
        }
        // Aqui iria el envio por correo electronico (aun no hay servidor de correo configurado)
        log.info("Codigo de recuperacion generado para {} (sin servicio de correo no se puede enviar).", correo);
        return null;
    }

    // ------------------------------------------------ recuperar: paso 2 (verificar codigo)
    /** noRollbackFor: los intentos fallidos se guardan aunque se lance el error. */
    @Transactional(noRollbackFor = ApiException.class)
    public String verificarCodigo(String email, String code, String ip) {
        String correo = (email == null) ? "" : email.trim().toLowerCase();
        String clave = "verify:" + correo + "|" + ip;
        if (limitador.excede(clave, 8, VENTANA_LOGIN)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos. Espera unos minutos e inténtalo de nuevo.", "RATE_LIMIT", null);
        }
        Usuario u = correo.isEmpty() ? null : usuarios.findByCorreoIgnoreCase(correo).orElse(null);
        RecuperacionClave r = (u == null) ? null
                : recuperaciones.findFirstByUsuario_IdUsuarioAndUsadoEnIsNullOrderByIdRecuperacionDesc(u.getIdUsuario())
                        .orElse(null);
        LocalDateTime ahora = LocalDateTime.now();

        boolean vigente = r != null && r.getResetTokenHash() == null
                && r.getExpiraEn().isAfter(ahora) && r.getIntentos() < MAX_INTENTOS_CODIGO;
        if (vigente) {
            r.setIntentos(r.getIntentos() + 1);
        }
        boolean correcto = vigente && code != null && code.matches("\\d{6}")
                && encoder.matches(code, r.getCodigoHash());
        if (!correcto) {
            limitador.registrar(clave, VENTANA_LOGIN);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Código incorrecto o vencido.", "INVALID_CODE", null);
        }
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        String resetToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        r.setResetTokenHash(sha256(resetToken));
        r.setResetExpiraEn(ahora.plusMinutes(15));
        limitador.reiniciar(clave);
        return resetToken;
    }

    // ---------------------------------------------- recuperar: paso 3 (nueva contrasena)
    @Transactional(noRollbackFor = ApiException.class)
    public void restablecer(String email, String resetToken, String password, String ip) {
        Map<String, String> err = new LinkedHashMap<>();
        validarClave(password, err);
        if (!err.isEmpty()) {
            throw ApiException.invalido(err);
        }
        String correo = (email == null) ? "" : email.trim().toLowerCase();
        String clave = "reset:" + ip;
        if (limitador.excede(clave, 10, VENTANA_LOGIN)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos. Espera unos minutos e inténtalo de nuevo.", "RATE_LIMIT", null);
        }
        Usuario u = correo.isEmpty() ? null : usuarios.findByCorreoIgnoreCase(correo).orElse(null);
        RecuperacionClave r = (u == null) ? null
                : recuperaciones
                        .findFirstByUsuario_IdUsuarioAndUsadoEnIsNullAndResetTokenHashIsNotNullOrderByIdRecuperacionDesc(
                                u.getIdUsuario())
                        .orElse(null);
        boolean valido = r != null && u.getEstado() == EstadoActivo.ACTIVO && resetToken != null
                && r.getResetExpiraEn() != null && r.getResetExpiraEn().isAfter(LocalDateTime.now())
                && MessageDigest.isEqual(sha256(resetToken).getBytes(StandardCharsets.UTF_8),
                        r.getResetTokenHash().getBytes(StandardCharsets.UTF_8));
        if (!valido) {
            limitador.registrar(clave, VENTANA_LOGIN);
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "El permiso para cambiar la contraseña venció. Pide un código nuevo.", "INVALID_RESET", null);
        }
        r.setUsadoEn(LocalDateTime.now());
        u.setPasswordHash(encoder.encode(password));
        usuarios.save(u);
    }

    private static String sha256(String texto) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(h);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
