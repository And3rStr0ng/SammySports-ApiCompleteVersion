package com.sammysports.config;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.sammysports.api.SesionUsuario;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Seguridad REAL (en el servidor). Se aplica a las rutas registradas en WebConfig:
 *  - /api/auth/me                       -> cualquier usuario con sesion
 *  - /api/pedidos/**, /api/cotizaciones,
 *    /api/metodos-pago, /api/diagnostico -> solo rol ADMIN (401 sin sesion, 403 si no es admin)
 *  - /admin/*.html                      -> solo ADMIN (si no, redirige al inicio de sesion)
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Value("${sammy.protect-admin-pages:true}")
    private boolean protegerPaginasAdmin;

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws IOException {
        String ruta = req.getRequestURI();
        Long id = SesionUsuario.idActual(req);

        if (ruta.startsWith("/admin/")) {
            if (!protegerPaginasAdmin || SesionUsuario.esAdmin(req)) {
                return true;
            }
            String next = ruta.substring(1); // admin/Pedidos.html (como lo espera guard.js)
            res.sendRedirect("/inicioSesion.html?next=" + URLEncoder.encode(next, StandardCharsets.UTF_8));
            return false;
        }

        if (id == null) {
            return error(res, 401, "Inicia sesión para continuar.", "UNAUTHENTICATED");
        }
        if (ruta.startsWith("/api/auth/")) {
            return true; // /api/auth/me: basta con tener sesion
        }
        if (!SesionUsuario.esAdmin(req)) {
            return error(res, 403, "No tienes permiso para hacer esto.", "FORBIDDEN");
        }
        return true;
    }

    private boolean error(HttpServletResponse res, int status, String mensaje, String code) throws IOException {
        res.setStatus(status);
        res.setCharacterEncoding("UTF-8");
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"message\":\"" + mensaje + "\",\"code\":\"" + code + "\"}");
        return false;
    }
}
