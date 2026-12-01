package com.sammysports.api;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

/** Reportes y Configuracion del admin. Solo admin (/api/admin/** en AuthInterceptor). */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class ReportePerfilController {

    private final ReporteService reportes;
    private final PerfilService perfil;

    /** ?meses=3|6|12 (por defecto 6). */
    @GetMapping("/reportes/resumen")
    public Map<String, Object> resumen(@RequestParam(defaultValue = "6") int meses) {
        if (meses != 3 && meses != 6 && meses != 12) {
            throw ApiException.invalido("Elige 3, 6 o 12 meses.", "meses");
        }
        return reportes.resumen(meses);
    }

    @GetMapping("/configuracion")
    public Map<String, Object> configuracion(HttpServletRequest req) {
        return perfil.obtener(SesionUsuario.idActual(req));
    }

    @PutMapping("/configuracion")
    public Map<String, Object> guardar(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        return perfil.guardar(SesionUsuario.idActual(req), body);
    }
}
