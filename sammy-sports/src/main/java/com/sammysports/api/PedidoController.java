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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

/** /api/pedidos/** y /api/metodos-pago: solo rol admin (lo exige AuthInterceptor). */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoService pedidos;

    @GetMapping("/pedidos")
    public Map<String, Object> listar() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("items", pedidos.listar());
        return r;
    }

    @GetMapping("/pedidos/{id}")
    public Map<String, Object> obtener(@PathVariable String id) {
        return pedidos.obtener(id);
    }

    @PostMapping("/pedidos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crear(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        return pedidos.crear(body, SesionUsuario.idActual(req));
    }

    @PatchMapping("/pedidos/{id}")
    public Map<String, Object> actualizar(@PathVariable String id, @RequestBody Map<String, Object> body,
            HttpServletRequest req) {
        return pedidos.actualizar(id, body, SesionUsuario.idActual(req));
    }

    @DeleteMapping("/pedidos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable String id) {
        pedidos.eliminar(id);
    }

    @GetMapping("/pedidos/{id}/pagos")
    public Map<String, Object> pagos(@PathVariable String id) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("items", pedidos.listarPagos(id));
        return r;
    }

    @PostMapping("/pedidos/{id}/pagos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> registrarPago(@PathVariable String id, @RequestBody Map<String, Object> body,
            HttpServletRequest req) {
        return pedidos.registrarPago(id, body, SesionUsuario.idActual(req));
    }

    @PostMapping("/pedidos/{id}/pagos/{pagoId}/anular")
    public Map<String, Object> anularPago(@PathVariable String id, @PathVariable Long pagoId,
            @RequestBody Map<String, Object> body) {
        return pedidos.anularPago(id, pagoId, body);
    }

    @GetMapping("/metodos-pago")
    public Map<String, Object> metodosPago() {
        List<Map<String, Object>> lista = pedidos.metodosPago();
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("items", lista);
        return r;
    }
}
