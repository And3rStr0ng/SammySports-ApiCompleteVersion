package com.sammysports.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sammysports.model.Usuario;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

/** Endpoints /api/auth/* del contrato (docs/API_CONTRATO.md). */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String MENSAJE_CODIGO =
            "Si el correo está registrado, te enviamos un código de 6 dígitos.";

    private final AuthService auth;

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        Object pw = body.get("password");
        Usuario u = auth.autenticar(Entradas.texto(body.get("email")),
                (pw instanceof String s) ? s : null, req.getRemoteAddr());
        SesionUsuario.iniciar(req, u);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("token", null); // la sesion va en una cookie httpOnly (USE_COOKIES: true)
        r.put("user", auth.usuarioJson(u));
        return r;
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, Object> body) {
        Usuario u = auth.registrar(body);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("user", auth.usuarioJson(u));
        return r;
    }

    @GetMapping("/me")
    public Map<String, Object> me(HttpServletRequest req) {
        Usuario u;
        try {
            u = auth.usuarioActual(SesionUsuario.idActual(req));
        } catch (ApiException e) {
            SesionUsuario.cerrar(req);
            throw e;
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("user", auth.usuarioJson(u));
        return r;
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(HttpServletRequest req) {
        SesionUsuario.cerrar(req);
        return new LinkedHashMap<>();
    }

    @PostMapping("/forgot-password")
    public Map<String, Object> forgot(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        String devCode = auth.solicitarCodigo(Entradas.texto(body.get("email")), req.getRemoteAddr());
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("message", MENSAJE_CODIGO); // la misma respuesta exista o no el correo
        if (devCode != null) {
            r.put("devCode", devCode);
        }
        return r;
    }

    @PostMapping("/verify-code")
    public Map<String, Object> verify(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        String token = auth.verificarCodigo(Entradas.texto(body.get("email")),
                Entradas.texto(body.get("code")), req.getRemoteAddr());
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("resetToken", token);
        return r;
    }

    @PostMapping("/reset-password")
    public Map<String, Object> reset(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        Object pw = body.get("password");
        auth.restablecer(Entradas.texto(body.get("email")), Entradas.texto(body.get("resetToken")),
                (pw instanceof String s) ? s : null, req.getRemoteAddr());
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("message", "Contraseña actualizada. Ya puedes iniciar sesión.");
        return r;
    }
}
