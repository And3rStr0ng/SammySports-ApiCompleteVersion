package com.sammysports.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class QuoteController {

    private final QuoteService quotes;

    /** Publico: lo usan la tienda (cotizacion.html) y el formulario del inicio. */
    @PostMapping("/quotes")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crear(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        return quotes.crear(body, SesionUsuario.idActual(req), req.getRemoteAddr());
    }

    /** Solo admin (lo exige AuthInterceptor). */
    @GetMapping("/cotizaciones")
    public Map<String, Object> listar() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("items", quotes.listar());
        return r;
    }
}
