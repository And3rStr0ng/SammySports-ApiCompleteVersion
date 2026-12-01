package com.sammysports.api;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;

/**
 * Catalogo.
 *  Publico : GET /api/products, GET /api/products/{slug}, GET /api/categories
 *  Admin   : /api/admin/productos/** y POST /api/admin/imagenes (lo exige AuthInterceptor)
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoService productos;
    private final ImagenService imagenes;

    @GetMapping("/products")
    public Map<String, Object> catalogo() {
        return items(productos.listarPublico());
    }

    @GetMapping("/products/{slug}")
    public Map<String, Object> detalle(@PathVariable String slug) {
        return productos.detallePublico(slug);
    }

    @GetMapping("/categories")
    public Map<String, Object> categorias() {
        return items(productos.categorias());
    }

    @GetMapping("/admin/productos")
    public Map<String, Object> listarAdmin() {
        return items(productos.listarAdmin());
    }

    @PostMapping("/admin/productos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crear(@RequestBody Map<String, Object> body) {
        return productos.crear(body);
    }

    @PatchMapping("/admin/productos/{slug}")
    public Map<String, Object> actualizar(@PathVariable String slug, @RequestBody Map<String, Object> body) {
        return productos.actualizar(slug, body);
    }

    @DeleteMapping("/admin/productos/{slug}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable String slug) {
        productos.eliminar(slug);
    }

    @PostMapping("/admin/imagenes")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> subir(@RequestParam("archivo") MultipartFile archivo) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("path", imagenes.guardar(archivo));
        return r;
    }

    private static Map<String, Object> items(List<Map<String, Object>> lista) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("items", lista);
        return r;
    }
}
