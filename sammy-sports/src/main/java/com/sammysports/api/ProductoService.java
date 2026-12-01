package com.sammysports.api;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sammysports.model.Categoria;
import com.sammysports.model.Producto;
import com.sammysports.model.ProductoImagen;
import com.sammysports.repository.CategoriaRepository;
import com.sammysports.repository.ProductoImagenRepository;
import com.sammysports.repository.ProductoRepository;

import lombok.RequiredArgsConstructor;

/** Catalogo: lectura publica para la tienda y CRUD para el panel de administracion. */
@Service
@RequiredArgsConstructor
public class ProductoService {

    static final int MAX_IMAGENES = 10;
    // Solo rutas internas del sitio (img/... o uploads/...): nada de URLs externas ni "..".
    private static final Pattern RUTA = Pattern.compile("^(img|uploads)/[A-Za-z0-9_./-]{1,240}$");

    private final ProductoRepository productos;
    private final ProductoImagenRepository imagenes;
    private final CategoriaRepository categorias;

    /* ------------------------- Lectura publica ------------------------- */

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarPublico() {
        return aDto(productos.catalogoPublico());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detallePublico(String slug) {
        Producto p = productos.buscarConCategoria(slug)
                .filter(x -> Boolean.TRUE.equals(x.getActivo()) && Boolean.TRUE.equals(x.getCategoria().getActiva()))
                .orElseThrow(() -> ApiException.noEncontrado("Producto no encontrado."));
        return aDto(List.of(p)).get(0);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> categorias() {
        List<Map<String, Object>> r = new ArrayList<>();
        for (Categoria c : categorias.findByActivaTrueOrderByIdCategoriaAsc()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("slug", c.getSlug());
            m.put("name", c.getNombreCategoria());
            r.add(m);
        }
        return r;
    }

    /* ------------------------- Panel de administracion ------------------------- */

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarAdmin() {
        return aDto(productos.catalogoAdmin());
    }

    @Transactional
    public Map<String, Object> crear(Map<String, Object> body) {
        Datos d = validar(body, true);
        Producto p = Producto.builder()
                .codigo(nuevoCodigo(d.categoria))
                .slug(nuevoSlug(d.nombre))
                .nombreProducto(d.nombre)
                .descripcion(d.descripcion)
                .precioUnitario(d.precio)
                .categoria(d.categoria)
                .disponible(d.disponible)
                .activo(d.activo)
                .build();
        p = productos.save(p);
        guardarImagenes(p, d.imagenes);
        return aDto(List.of(p)).get(0);
    }

    /** Edicion parcial: solo cambia lo que venga en el JSON (permite "ocultar" con {activo:false}). */
    @Transactional
    public Map<String, Object> actualizar(String slug, Map<String, Object> body) {
        Producto p = productos.buscarConCategoria(slug)
                .orElseThrow(() -> ApiException.noEncontrado("Producto no encontrado."));
        Datos d = validar(body, false);
        if (d.nombre != null) {
            p.setNombreProducto(d.nombre);
        }
        if (body.containsKey("descripcion")) {
            p.setDescripcion(d.descripcion);
        }
        if (d.precio != null) {
            p.setPrecioUnitario(d.precio);
        }
        if (d.categoria != null) {
            p.setCategoria(d.categoria);
        }
        if (d.disponible != null) {
            p.setDisponible(d.disponible);
        }
        if (d.activo != null) {
            p.setActivo(d.activo);
        }
        productos.save(p);
        if (d.imagenes != null) {
            guardarImagenes(p, d.imagenes);
        }
        return aDto(List.of(p)).get(0);
    }

    /** Borra de verdad solo si nadie lo ha cotizado; si no, hay que ocultarlo. */
    @Transactional
    public void eliminar(String slug) {
        Producto p = productos.findBySlug(slug)
                .orElseThrow(() -> ApiException.noEncontrado("Producto no encontrado."));
        try {
            productos.delete(p);
            productos.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Este producto ya aparece en cotizaciones o pedidos y no se puede borrar. Ocúltalo del catálogo.",
                    "IN_USE", null);
        }
    }

    /* ------------------------- Internos ------------------------- */

    /** Valores ya validados. Con completo=true exige nombre, categoria y precio. */
    private static final class Datos {
        String nombre;
        String descripcion;
        BigDecimal precio;
        Categoria categoria;
        Boolean disponible;
        Boolean activo;
        List<String> imagenes;
    }

    private Datos validar(Map<String, Object> body, boolean completo) {
        Map<String, String> err = new LinkedHashMap<>();
        Datos d = new Datos();

        if (body.containsKey("nombre") || completo) {
            String n = Entradas.texto(body.get("nombre"));
            if (n == null || n.isEmpty()) {
                err.put("nombre", "Escribe el nombre del uniforme.");
            } else if (n.length() > 150) {
                err.put("nombre", "El nombre es demasiado largo (máx. 150).");
            } else {
                d.nombre = n;
            }
        }
        if (body.containsKey("descripcion") || completo) {
            String t = Entradas.texto(body.get("descripcion"));
            if (t != null && t.length() > 2000) {
                err.put("descripcion", "La descripción es demasiado larga (máx. 2000).");
            } else {
                d.descripcion = (t == null || t.isEmpty()) ? null : t;
            }
        }
        if (body.containsKey("precio") || completo) {
            BigDecimal pr = Entradas.dinero(body.get("precio"));
            if (pr == null || pr.signum() <= 0) {
                err.put("precio", "Escribe un precio mayor a 0.");
            } else {
                d.precio = pr;
            }
        }
        if (body.containsKey("categoria") || completo) {
            String slugCat = Entradas.texto(body.get("categoria"));
            d.categoria = slugCat == null ? null : categorias.findBySlug(slugCat).orElse(null);
            if (d.categoria == null) {
                err.put("categoria", "Elige una categoría válida.");
            }
        }
        if (body.containsKey("disponible")) {
            d.disponible = booleano(body.get("disponible"));
        } else if (completo) {
            d.disponible = true;
        }
        if (body.containsKey("activo")) {
            d.activo = booleano(body.get("activo"));
        } else if (completo) {
            d.activo = true;
        }
        if (body.containsKey("imagenes") || completo) {
            List<String> rutas = new ArrayList<>();
            for (Object o : Entradas.lista(body.get("imagenes"))) {
                String r = Entradas.texto(o);
                if (r == null || !RUTA.matcher(r).matches() || r.contains("..")) {
                    err.put("imagenes", "Una de las imágenes tiene una ruta no válida.");
                    break;
                }
                if (!rutas.contains(r)) {
                    rutas.add(r);
                }
            }
            if (rutas.size() > MAX_IMAGENES) {
                err.put("imagenes", "Máximo " + MAX_IMAGENES + " imágenes por producto.");
            }
            d.imagenes = rutas;
        }
        if (!err.isEmpty()) {
            throw ApiException.invalido(err);
        }
        return d;
    }

    private static Boolean booleano(Object v) {
        if (v instanceof Boolean b) {
            return b;
        }
        String s = String.valueOf(v);
        if ("true".equalsIgnoreCase(s)) {
            return true;
        }
        if ("false".equalsIgnoreCase(s)) {
            return false;
        }
        throw ApiException.invalido("Valor no válido (true/false).", "activo");
    }

    private void guardarImagenes(Producto p, List<String> rutas) {
        imagenes.borrarDe(p);
        int orden = 1;
        for (String r : rutas) {
            imagenes.save(ProductoImagen.builder().producto(p).ruta(r).orden(orden).esPrincipal(orden == 1).build());
            orden++;
        }
    }

    /** FUT-006: 3 primeras letras del slug de la categoria + consecutivo libre. */
    private String nuevoCodigo(Categoria c) {
        String prefijo = c.getSlug().substring(0, Math.min(3, c.getSlug().length())).toUpperCase();
        int n = 1;
        String codigo;
        do {
            codigo = String.format("%s-%03d", prefijo, n++);
        } while (productos.existsByCodigo(codigo));
        return codigo;
    }

    private String nuevoSlug(String nombre) {
        String base = Normalizer.normalize(nombre.toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
        if (base.isEmpty()) {
            base = "producto";
        }
        if (base.length() > 70) {
            base = base.substring(0, 70).replaceAll("-+$", "");
        }
        String slug = base;
        int n = 2;
        while (productos.existsBySlug(slug)) {
            slug = base + "-" + n++;
        }
        return slug;
    }

    private List<Map<String, Object>> aDto(List<Producto> lista) {
        Map<Long, List<String>> rutas = new LinkedHashMap<>();
        if (!lista.isEmpty()) {
            for (ProductoImagen i : imagenes.deProductos(lista)) {
                rutas.computeIfAbsent(i.getProducto().getIdProducto(), k -> new ArrayList<>()).add(i.getRuta());
            }
        }
        List<Map<String, Object>> r = new ArrayList<>();
        for (Producto p : lista) {
            List<String> imgs = rutas.getOrDefault(p.getIdProducto(), List.of());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getSlug());          // = productId que usa el carrito y POST /quotes
            m.put("code", p.getCodigo());
            m.put("name", p.getNombreProducto());
            m.put("description", p.getDescripcion() == null ? "" : p.getDescripcion());
            m.put("price", p.getPrecioUnitario());
            Map<String, Object> cat = new LinkedHashMap<>();
            cat.put("slug", p.getCategoria().getSlug());
            cat.put("name", p.getCategoria().getNombreCategoria());
            m.put("category", cat);
            m.put("available", p.getDisponible());
            m.put("active", p.getActivo());
            m.put("image", imgs.isEmpty() ? null : imgs.get(0));
            m.put("images", imgs);
            r.add(m);
        }
        return r;
    }
}
