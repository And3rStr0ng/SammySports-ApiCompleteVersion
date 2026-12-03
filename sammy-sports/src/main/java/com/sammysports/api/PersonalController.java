package com.sammysports.api;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

/** Personal y nómina. Solo admin (/api/admin/** en AuthInterceptor). */
@RestController
@RequestMapping("/api/admin/personal")
@RequiredArgsConstructor
public class PersonalController {

    private final PersonalService personal;

    @GetMapping
    public Map<String, Object> listar() {
        return personal.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crear(@RequestBody Map<String, Object> body) {
        return personal.crear(body);
    }

    @DeleteMapping("/{codigo}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void darDeBaja(@PathVariable String codigo) {
        personal.darDeBaja(codigo);
    }

    @PostMapping("/{codigo}/adelantos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> adelanto(@PathVariable String codigo, @RequestBody Map<String, Object> body) {
        return personal.registrarAdelanto(codigo, body);
    }

    @PostMapping("/{codigo}/produccion")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> produccion(@PathVariable String codigo, @RequestBody Map<String, Object> body) {
        return personal.registrarProduccion(codigo, body);
    }

    /** Lotes: comprobantes de todos los que tienen algo pendiente (para el PDF por lote). */
    @GetMapping("/comprobantes")
    public Map<String, Object> comprobantes() {
        return personal.comprobantes();
    }

    @GetMapping("/{codigo}/comprobante")
    public Map<String, Object> comprobante(@PathVariable String codigo) {
        return personal.comprobante(codigo);
    }
}
