package com.sammysports.api;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

/** Insumos, consumo de materiales y gastos operativos. Solo admin (/api/admin/** en AuthInterceptor). */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class InsumoController {

    private final InsumoService insumos;
    private final GastoService gastos;

    /* ---- Insumos ---- */

    @GetMapping("/insumos")
    public Map<String, Object> listar() {
        return items(insumos.listar());
    }

    @PostMapping("/insumos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crear(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        return insumos.crear(body, SesionUsuario.idActual(req));
    }

    /** Próximo código libre (cuenta también los insumos eliminados). */
    @GetMapping("/insumos/siguiente-sku")
    public Map<String, Object> siguienteSku() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("sku", insumos.siguienteSku());
        return r;
    }

    /* ---- Categorías de insumo ---- */

    @GetMapping("/insumos/categorias")
    public Map<String, Object> categorias() {
        return items(insumos.listarCategorias());
    }

    @PostMapping("/insumos/categorias")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearCategoria(@RequestBody Map<String, Object> body) {
        return insumos.crearCategoria(body);
    }

    @DeleteMapping("/insumos/{sku}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable String sku) {
        insumos.eliminar(sku);
    }

    /* ---- Consumos ---- */

    /** ?fecha=aaaa-mm-dd (un dia) o ?desde=...&hasta=... ; sin parametros = hoy. */
    @GetMapping("/consumos")
    public Map<String, Object> consumos(@RequestParam(required = false) String fecha,
            @RequestParam(required = false) String desde, @RequestParam(required = false) String hasta) {
        LocalDate[] r = rango(fecha, desde, hasta);
        return items(insumos.consumos(r[0], r[1]));
    }

    @PostMapping("/consumos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> registrar(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        return insumos.registrarConsumo(body, SesionUsuario.idActual(req));
    }

    @DeleteMapping("/consumos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarConsumo(@PathVariable Long id) {
        insumos.eliminarConsumo(id);
    }

    /* ---- Gastos operativos ---- */

    @GetMapping("/gastos")
    public Map<String, Object> gastos(@RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta) {
        LocalDate[] r = rango(null, desde, hasta);
        return items(gastos.listar(r[0], r[1]));
    }

    @GetMapping("/gastos/categorias")
    public Map<String, Object> categoriasGasto() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("items", gastos.categorias());
        return r;
    }

    @PostMapping("/gastos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearGasto(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        return gastos.crear(body, SesionUsuario.idActual(req));
    }

    @DeleteMapping("/gastos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarGasto(@PathVariable Long id) {
        gastos.eliminar(id);
    }

    private static LocalDate[] rango(String fecha, String desde, String hasta) {
        if (fecha != null && !fecha.isBlank()) {
            LocalDate d = Fechas.leer(fecha, "fecha");
            return new LocalDate[] { d, d };
        }
        if (desde != null && !desde.isBlank() && hasta != null && !hasta.isBlank()) {
            LocalDate a = Fechas.leer(desde, "desde");
            LocalDate b = Fechas.leer(hasta, "hasta");
            if (b.isBefore(a)) {
                throw ApiException.invalido("'hasta' no puede ser anterior a 'desde'.", "hasta");
            }
            return new LocalDate[] { a, b };
        }
        LocalDate hoy = Fechas.hoy();
        return new LocalDate[] { hoy, hoy };
    }

    private static Map<String, Object> items(List<?> lista) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("items", lista);
        return r;
    }
}
