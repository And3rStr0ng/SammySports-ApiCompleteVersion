package com.sammysports.api;

import com.sammysports.model.Usuario;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** Lee y escribe en la sesion del servidor (cookie JSESSIONID, httpOnly) quien inicio sesion. */
public final class SesionUsuario {

    private static final String ID = "sammy.usuarioId";
    private static final String ROL = "sammy.rol";

    private SesionUsuario() {
    }

    /** Crea una sesion NUEVA (descarta la anterior: evita fijacion de sesion). */
    public static void iniciar(HttpServletRequest req, Usuario usuario) {
        HttpSession vieja = req.getSession(false);
        if (vieja != null) {
            vieja.invalidate();
        }
        HttpSession nueva = req.getSession(true);
        nueva.setAttribute(ID, usuario.getIdUsuario());
        nueva.setAttribute(ROL, usuario.getRol().name());
    }

    public static void cerrar(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        if (s != null) {
            s.invalidate();
        }
    }

    /** Id del usuario con sesion, o null si no hay sesion. */
    public static Long idActual(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        if (s == null) {
            return null;
        }
        Object v = s.getAttribute(ID);
        return (v instanceof Long id) ? id : null;
    }

    public static boolean esAdmin(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        return s != null && "ADMIN".equals(s.getAttribute(ROL));
    }
}
