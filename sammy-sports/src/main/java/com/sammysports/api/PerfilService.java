package com.sammysports.api;

import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sammysports.model.Configuracion;
import com.sammysports.model.Usuario;
import com.sammysports.repository.ConfiguracionRepository;
import com.sammysports.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

/**
 * Pantalla Configuracion: el perfil del admin va en la tabla usuario (nombre, telefono, correo,
 * contrasena); preferencias, datos de la empresa, foto y 2FA van en configuracion (clave/valor).
 */
@Service
@RequiredArgsConstructor
public class PerfilService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern TELEFONO = Pattern.compile("^\\+\\d{10,15}$");
    private static final Pattern FOTO = Pattern.compile("^uploads/[A-Za-z0-9_./-]{1,200}$");
    private static final List<String> IDIOMAS = List.of("Español", "Inglés");
    private static final List<String> MONEDAS = List.of("COP ($)", "USD ($)");
    private static final Duration VENTANA = Duration.ofMinutes(15);

    private final UsuarioRepository usuarios;
    private final ConfiguracionRepository config;
    private final PasswordEncoder encoder;
    private final LimitadorIntentos limitador;
    private final AuthService auth;

    // Claves en la tabla configuracion (las del perfil llevan el id del usuario)
    private static String kFoto(Long id) { return "perfil.foto." + id; }
    private static String k2fa(Long id) { return "perfil.2fa." + id; }

    @Transactional(readOnly = true)
    public Map<String, Object> obtener(Long idUsuario) {
        Usuario u = auth.usuarioActual(idUsuario);
        Map<String, String> c = leer(idUsuario);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("nombre", u.getNombreCompleto());
        r.put("telefono", u.getTelefono() == null ? "" : u.getTelefono());
        r.put("correo", u.getCorreo());
        r.put("foto", c.getOrDefault(kFoto(idUsuario), ""));
        poner(r, "idioma", c.get("pref.idioma"));
        poner(r, "moneda", c.get("pref.moneda"));
        ponerBool(r, "stock", c.get("notif.stock"));
        ponerBool(r, "pedidos", c.get("notif.pedidos"));
        ponerBool(r, "resumen", c.get("notif.resumen"));
        poner(r, "nit", c.get("empresa.nit"));
        poner(r, "representante", c.get("empresa.representante"));
        poner(r, "direccion", c.get("empresa.direccion"));
        ponerBool(r, "dosFactores", c.get(k2fa(idUsuario)));
        return r;
    }

    @Transactional
    public Map<String, Object> guardar(Long idUsuario, Map<String, Object> d) {
        Usuario u = auth.usuarioActual(idUsuario);
        Map<String, String> err = new LinkedHashMap<>();

        String nombre = Entradas.texto(d.get("nombre"));
        if (nombre == null || nombre.length() < 2 || nombre.length() > 150) {
            err.put("nombre", "Escribe tu nombre completo (2 a 150 caracteres).");
        }
        String correo = Entradas.texto(d.get("correo"));
        if (correo == null || correo.length() > 100 || !EMAIL.matcher(correo).matches()) {
            err.put("correo", "Escribe un correo válido.");
        } else {
            correo = correo.toLowerCase();
            String c = correo;
            if (usuarios.findByCorreoIgnoreCase(c).filter(x -> !x.getIdUsuario().equals(idUsuario)).isPresent()) {
                throw new ApiException(HttpStatus.CONFLICT, "Ese correo ya está registrado.", "EMAIL_EXISTS",
                        Map.of("correo", "Correo ya registrado."));
            }
        }
        String telefono = Entradas.texto(d.get("telefono"));
        if (telefono != null) {
            telefono = telefono.replaceAll("[\\s()-]", "");
        }
        if (telefono != null && !telefono.isEmpty()) {
            if (telefono.matches("\\d{10}")) {
                telefono = "+57" + telefono;               // 3001234567 -> +573001234567
            } else if (telefono.matches("57\\d{10}")) {
                telefono = "+" + telefono;                 // 573001234567 -> +573001234567
            }
            if (!TELEFONO.matcher(telefono).matches()) {
                err.put("telefono", "Teléfono no válido. Ejemplos: 3001234567 o +573001234567.");
            }
        }
        String idioma = Entradas.texto(d.get("idioma"));
        if (idioma != null && !idioma.isEmpty() && !IDIOMAS.contains(idioma)) {
            err.put("idioma", "Idioma no válido.");
        }
        String moneda = Entradas.texto(d.get("moneda"));
        if (moneda != null && !moneda.isEmpty() && !MONEDAS.contains(moneda)) {
            err.put("moneda", "Moneda no válida.");
        }
        String nit = limite(Entradas.texto(d.get("nit")), 40, "nit", err);
        String repr = limite(Entradas.texto(d.get("representante")), 120, "representante", err);
        String dir = limite(Entradas.texto(d.get("direccion")), 300, "direccion", err);
        String foto = Entradas.texto(d.get("foto"));
        if (foto != null && !foto.isEmpty() && (!FOTO.matcher(foto).matches() || foto.contains(".."))) {
            err.put("foto", "La foto no es válida. Súbela de nuevo.");
        }

        // Cambio de contrasena: exige la actual y la nueva con las mismas reglas del registro
        String nueva = d.get("nueva") == null ? "" : String.valueOf(d.get("nueva"));
        String actual = d.get("actual") == null ? "" : String.valueOf(d.get("actual"));
        boolean cambiaClave = !nueva.isEmpty();
        if (cambiaClave) {
            if (nueva.length() < 8) {
                err.put("nueva", "Mínimo 8 caracteres.");
            } else if (nueva.getBytes(StandardCharsets.UTF_8).length > 72) {
                err.put("nueva", "Máximo 72 caracteres.");
            }
            if (actual.isEmpty()) {
                err.put("actual", "Escribe tu contraseña actual para cambiarla.");
            }
        }
        if (!err.isEmpty()) {
            throw ApiException.invalido(err);
        }

        if (cambiaClave) {
            String clave = "pwd:" + idUsuario;
            if (limitador.excede(clave, 5, VENTANA)) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "Demasiados intentos. Espera unos minutos e inténtalo de nuevo.", "RATE_LIMIT", null);
            }
            if (!encoder.matches(actual, u.getPasswordHash())) {
                limitador.registrar(clave, VENTANA);
                throw ApiException.invalido("La contraseña actual no es correcta.", "actual");
            }
            limitador.reiniciar(clave);
            u.setPasswordHash(encoder.encode(nueva));
        }

        u.setNombreCompleto(nombre);
        u.setCorreo(correo);
        u.setTelefono(telefono == null || telefono.isEmpty() ? null : telefono);
        usuarios.save(u);

        guardarClave(kFoto(idUsuario), foto);
        guardarClave("pref.idioma", idioma);
        guardarClave("pref.moneda", moneda);
        guardarClave("notif.stock", bool(d.get("stock")));
        guardarClave("notif.pedidos", bool(d.get("pedidos")));
        guardarClave("notif.resumen", bool(d.get("resumen")));
        guardarClave("empresa.nit", nit);
        guardarClave("empresa.representante", repr);
        guardarClave("empresa.direccion", dir);
        guardarClave(k2fa(idUsuario), bool(d.get("dosFactores")));

        Map<String, Object> r = obtener(idUsuario);
        r.put("usuario", auth.usuarioJson(u)); // el front actualiza la sesion con esto
        r.put("claveCambiada", cambiaClave);
        return r;
    }

    /* ------------------------------ Internos ------------------------------ */

    private Map<String, String> leer(Long idUsuario) {
        List<String> claves = List.of(kFoto(idUsuario), k2fa(idUsuario), "pref.idioma", "pref.moneda", "notif.stock",
                "notif.pedidos", "notif.resumen", "empresa.nit", "empresa.representante", "empresa.direccion");
        Map<String, String> r = new LinkedHashMap<>();
        for (Configuracion c : config.findAllById(claves)) {
            if (c.getValor() != null) {
                r.put(c.getClave(), c.getValor());
            }
        }
        return r;
    }

    private void guardarClave(String clave, String valor) {
        config.save(Configuracion.builder().clave(clave).valor(valor == null ? "" : valor).build());
    }

    private static String limite(String v, int max, String campo, Map<String, String> err) {
        if (v != null && v.length() > max) {
            err.put(campo, "Máximo " + max + " caracteres.");
        }
        return v;
    }

    private static String bool(Object v) {
        return (v instanceof Boolean b ? b : "true".equalsIgnoreCase(String.valueOf(v))) ? "true" : "false";
    }

    private static void poner(Map<String, Object> r, String k, String v) {
        if (v != null && !v.isEmpty()) {
            r.put(k, v);
        }
    }

    private static void ponerBool(Map<String, Object> r, String k, String v) {
        if (v != null && !v.isEmpty()) {
            r.put(k, "true".equals(v));
        }
    }
}
