package com.sammysports.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

/**
 * Sirve las paginas HTML (src/main/resources/templates) con Thymeleaf usando
 * las MISMAS rutas que tenian los archivos (catalogo.html, admin/Pedidos.html...),
 * para que los enlaces relativos y las rutas a css/js/img sigan funcionando sin cambios.
 * Las variables solo aceptan letras y numeros: nadie puede pedir una plantilla arbitraria.
 */
@Controller
public class PaginaController {

    @GetMapping("/")
    public String inicio() {
        return "index";
    }

    @GetMapping("/{pagina:[A-Za-z0-9]+}.html")
    public String publica(@PathVariable String pagina) {
        return vista(pagina);
    }

    @GetMapping("/admin/{pagina:[A-Za-z0-9]+}.html")
    public String admin(@PathVariable String pagina) {
        return vista("admin/" + pagina);
    }

    // Devuelve 404 si la plantilla no existe (en vez de un error 500 de Thymeleaf)
    private String vista(String nombre) {
        if (!new ClassPathResource("templates/" + nombre + ".html").exists()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pagina no encontrada");
        }
        return nombre;
    }
}
