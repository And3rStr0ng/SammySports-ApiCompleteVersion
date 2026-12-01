package com.sammysports.api;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sammysports.model.Cotizacion;
import com.sammysports.model.DetalleCotizacion;
import com.sammysports.model.Producto;
import com.sammysports.model.Usuario;
import com.sammysports.model.enums.OrigenCotizacion;
import com.sammysports.repository.CotizacionRepository;
import com.sammysports.repository.DetalleCotizacionRepository;
import com.sammysports.repository.ProductoRepository;
import com.sammysports.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

/** POST /api/quotes (publico) y listado para el panel. El precio SIEMPRE lo pone el servidor. */
@Service
@RequiredArgsConstructor
public class QuoteService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern TELEFONO = Pattern.compile("^\\+\\d{10,15}$");
    private static final Set<String> TALLAS = Set.of("S", "M", "L", "XL");
    private static final int MAX_ITEMS = 50;

    private final CotizacionRepository cotizaciones;
    private final DetalleCotizacionRepository detalles;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;
    private final LimitadorIntentos limitador;

    @Transactional
    public Map<String, Object> crear(Map<String, Object> body, Long idUsuario, String ip) {
        String claveLimite = "quote:" + ip;
        if (limitador.excede(claveLimite, 10, Duration.ofHours(1))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Enviaste muchas cotizaciones seguidas. Inténtalo más tarde.", "RATE_LIMIT", null);
        }
        Map<String, String> err = new LinkedHashMap<>();

        Map<String, Object> cliente = Entradas.mapa(body.get("customer"));
        String nombre = Entradas.texto(cliente.get("name"));
        String telefono = Entradas.texto(cliente.get("phone"));
        String correo = Entradas.texto(cliente.get("email"));
        if (correo != null && correo.isEmpty()) {
            correo = null;
        }
        if (nombre == null || nombre.length() < 2) {
            err.put("customer.name", "Escribe tu nombre.");
        } else if (nombre.length() > 150) {
            err.put("customer.name", "Máximo 150 caracteres.");
        }
        if (telefono == null || !TELEFONO.matcher(telefono).matches()) {
            err.put("customer.phone", "Usa el formato +573001234567.");
        }
        if (correo != null && (correo.length() > 100 || !EMAIL.matcher(correo).matches())) {
            err.put("customer.email", "Escribe un correo válido.");
        }
        String notas = Entradas.texto(body.get("notes"));
        if (notas != null && notas.isEmpty()) {
            notas = null;
        }
        if (notas != null && notas.length() > 1000) {
            err.put("notes", "Máximo 1000 caracteres.");
        }

        boolean esHome = "web-home".equals(Entradas.texto(body.get("source")));
        OrigenCotizacion origen = esHome ? OrigenCotizacion.WEB_HOME : OrigenCotizacion.WEB_COTIZACION;

        String categoria = null;
        Integer cantidadEstimada = null;
        if (esHome) {
            Map<String, Object> solicitud = Entradas.mapa(body.get("request"));
            categoria = Entradas.texto(solicitud.get("category"));
            if (categoria != null && (categoria.isEmpty() || categoria.length() > 50)) {
                categoria = null;
            }
            if (solicitud.get("estimatedQuantity") != null) {
                cantidadEstimada = Entradas.entero(solicitud.get("estimatedQuantity"), 1, 9999);
                if (cantidadEstimada == null) {
                    err.put("request.estimatedQuantity", "Indica una cantidad entre 1 y 9999.");
                }
            }
        }

        List<Object> items = Entradas.lista(body.get("items"));
        if (!esHome && items.isEmpty()) {
            err.put("items", "Agrega al menos un artículo.");
        }
        if (items.size() > MAX_ITEMS) {
            err.put("items", "Máximo " + MAX_ITEMS + " artículos por cotización.");
        }

        // Lineas: el precio sale de la base de datos, nunca del navegador
        List<DetalleCotizacion> lineas = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        Cotizacion c = Cotizacion.builder().build();
        if (err.isEmpty()) {
            for (Object o : items) {
                Map<String, Object> it = Entradas.mapa(o);
                String slug = Entradas.texto(it.get("productId"));
                Producto p = (slug == null || slug.isEmpty()) ? null
                        : productos.findBySlugAndActivoTrue(slug).orElse(null);
                if (p == null) {
                    err.put("items", "Un artículo ya no está disponible. Revisa tu carrito.");
                    break;
                }
                Integer cantidad = Entradas.entero(it.get("quantity"), 1, 99);
                if (cantidad == null) {
                    err.put("items", "La cantidad de cada artículo debe estar entre 1 y 99.");
                    break;
                }
                String talla = Entradas.texto(it.get("size"));
                if (talla != null && talla.isEmpty()) {
                    talla = null;
                }
                if (talla != null) {
                    talla = talla.toUpperCase(Locale.ROOT);
                    if (!TALLAS.contains(talla)) {
                        err.put("items", "Talla no válida (usa S, M, L o XL).");
                        break;
                    }
                }
                lineas.add(DetalleCotizacion.builder()
                        .cotizacion(c)
                        .producto(p)
                        .nombreProducto(p.getNombreProducto())
                        .talla(talla)
                        .cantidad(cantidad)
                        .precioUnitario(p.getPrecioUnitario())
                        .build());
                total = total.add(p.getPrecioUnitario().multiply(BigDecimal.valueOf(cantidad)));
            }
        }
        if (!err.isEmpty()) {
            throw ApiException.invalido(err);
        }
        limitador.registrar(claveLimite, Duration.ofHours(1));

        c.setNombreContacto(nombre);
        c.setTelefonoContacto(telefono);
        c.setCorreoContacto(correo);
        c.setNotas(notas);
        c.setCategoriaInteres(categoria);
        c.setCantidadEstimada(cantidadEstimada);
        c.setOrigen(origen);
        c.setTotal(total);
        if (idUsuario != null) {
            Usuario u = usuarios.findById(idUsuario).orElse(null);
            c.setUsuario(u);
        }
        c = cotizaciones.save(c);
        c.setCodigo(String.format("COT-%06d", c.getIdCotizacion()));
        for (DetalleCotizacion d : lineas) {
            d.setCotizacion(c);
        }
        detalles.saveAll(lineas);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", c.getCodigo());
        r.put("status", "received");
        r.put("createdAt", Instant.now().toString());
        return r;
    }

    /** Listado para el panel (por ahora solo lectura). */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listar() {
        List<Cotizacion> lista = cotizaciones.findAllByOrderByIdCotizacionDesc();
        List<Long> ids = new ArrayList<>();
        for (Cotizacion c : lista) {
            ids.add(c.getIdCotizacion());
        }
        Map<Long, List<Map<String, Object>>> porCotizacion = new HashMap<>();
        if (!ids.isEmpty()) {
            Collection<DetalleCotizacion> todos = detalles.findByCotizacion_IdCotizacionIn(ids);
            for (DetalleCotizacion d : todos) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("productId", d.getProducto().getSlug());
                m.put("name", d.getNombreProducto());
                m.put("size", d.getTalla());
                m.put("quantity", d.getCantidad());
                m.put("unitPrice", d.getPrecioUnitario());
                porCotizacion.computeIfAbsent(d.getCotizacion().getIdCotizacion(), k -> new ArrayList<>()).add(m);
            }
        }
        List<Map<String, Object>> r = new ArrayList<>();
        for (Cotizacion c : lista) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getCodigo());
            m.put("estado", c.getEstado().name().toLowerCase(Locale.ROOT));
            m.put("origen", c.getOrigen().name().toLowerCase(Locale.ROOT));
            m.put("nombre", c.getNombreContacto());
            m.put("telefono", c.getTelefonoContacto());
            m.put("correo", c.getCorreoContacto());
            m.put("notas", c.getNotas());
            m.put("categoriaInteres", c.getCategoriaInteres());
            m.put("cantidadEstimada", c.getCantidadEstimada());
            m.put("total", c.getTotal());
            m.put("creadoEn", c.getCreadoEn() == null ? null : c.getCreadoEn().toString());
            m.put("items", porCotizacion.getOrDefault(c.getIdCotizacion(), new ArrayList<>()));
            r.add(m);
        }
        return r;
    }
}
