package com.sammysports.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sammysports.model.CategoriaMaterial;
import com.sammysports.model.Material;
import com.sammysports.model.MovimientoMaterial;
import com.sammysports.model.Pedido;
import com.sammysports.model.Proveedor;
import com.sammysports.model.Usuario;
import com.sammysports.model.enums.TipoMovimiento;
import com.sammysports.repository.CategoriaMaterialRepository;
import com.sammysports.repository.MaterialRepository;
import com.sammysports.repository.MovimientoMaterialRepository;
import com.sammysports.repository.PedidoRepository;
import com.sammysports.repository.ProveedorRepository;
import com.sammysports.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

/**
 * Insumos (materiales) y su consumo. El stock NO se guarda: es la suma de los movimientos
 * (INICIAL al registrar, CONSUMO en negativo al gastar), asi nunca se desincroniza.
 */
@Service
@RequiredArgsConstructor
public class InsumoService {

    private static final BigDecimal TOPE_CANTIDAD = new BigDecimal("9999999.99");

    private final MaterialRepository materiales;
    private final MovimientoMaterialRepository movimientos;
    private final ProveedorRepository proveedores;
    private final CategoriaMaterialRepository categorias;
    private final PedidoRepository pedidos;
    private final UsuarioRepository usuarios;

    /**
     * Siguiente INS-### = mayor número usado + 1, contando también los insumos eliminados (ocultos),
     * porque su código sigue en la base y no debe reutilizarse.
     */
    @Transactional(readOnly = true)
    public String siguienteSku() {
        int max = 0;
        for (String c : materiales.todosLosCodigos()) {
            if (c != null && c.matches("INS-\\d{1,8}")) {
                max = Math.max(max, Integer.parseInt(c.substring(4)));
            }
        }
        String sku = String.format("INS-%03d", max + 1);
        while (materiales.existsByCodigo(sku)) {
            sku = String.format("INS-%03d", ++max + 1);
        }
        return sku;
    }

    /* ---------------------------- Categorías ---------------------------- */

    private static final List<String> CATEGORIAS_BASE = List.of("Tela", "Hilo", "Herrajes", "Estampación");

    /** Categorías predefinidas + las que ya existen en la base (sin repetir, orden alfabético). */
    @Transactional(readOnly = true)
    public List<String> listarCategorias() {
        java.util.TreeMap<String, String> r = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (String base : CATEGORIAS_BASE) {
            r.put(base, base);
        }
        for (CategoriaMaterial c : categorias.findAll()) {
            r.putIfAbsent(c.getNombreCategoria(), c.getNombreCategoria());
        }
        return new ArrayList<>(r.values());
    }

    /** Crea una categoría nueva; si ya existe (sin importar mayúsculas) devuelve la existente. */
    @Transactional
    public Map<String, Object> crearCategoria(Map<String, Object> d) {
        String nombre = Entradas.texto(d.get("nombre"));
        Map<String, String> err = new LinkedHashMap<>();
        if (nombre == null || nombre.isEmpty()) {
            err.put("nombre", "Escribe el nombre de la categoría.");
        } else if (nombre.length() > 100) {
            err.put("nombre", "Máximo 100 caracteres.");
        }
        if (!err.isEmpty()) {
            throw ApiException.invalido(err);
        }
        String base = CATEGORIAS_BASE.stream().filter(c -> c.equalsIgnoreCase(nombre)).findFirst().orElse(null);
        String nombreFinal = base != null ? base : nombre;
        CategoriaMaterial cat = categorias.findByNombreCategoriaIgnoreCase(nombreFinal)
                .orElseGet(() -> categorias.save(CategoriaMaterial.builder().nombreCategoria(nombreFinal).build()));
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("nombre", cat.getNombreCategoria());
        return r;
    }

    /* ------------------------------ Insumos ------------------------------ */

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listar() {
        Map<Long, BigDecimal> stock = new HashMap<>();
        for (Object[] f : movimientos.stockPorMaterial()) {
            stock.put(((Number) f[0]).longValue(), (BigDecimal) f[1]);
        }
        List<Map<String, Object>> r = new ArrayList<>();
        for (Material m : materiales.activos()) {
            r.add(aMapa(m, stock.getOrDefault(m.getIdMaterial(), BigDecimal.ZERO)));
        }
        return r;
    }

    @Transactional
    public Map<String, Object> crear(Map<String, Object> d, Long idUsuario) {
        Map<String, String> err = new LinkedHashMap<>();

        String nombre = Entradas.texto(d.get("nombre"));
        if (nombre == null || nombre.isEmpty() || nombre.length() > 150) {
            err.put("nombre", "Escribe el nombre (máx. 150 caracteres).");
        }
        String categoria = Entradas.texto(d.get("categoria"));
        if (categoria == null || categoria.isEmpty() || categoria.length() > 100) {
            err.put("categoria", "Elige una categoría.");
        }
        String unidad = Entradas.texto(d.get("unidad"));
        if (unidad == null || unidad.isEmpty() || unidad.length() > 30) {
            err.put("unidad", "Elige la unidad de medida.");
        }
        BigDecimal stock = Entradas.dinero(d.get("stock"));
        if (stock == null || stock.compareTo(TOPE_CANTIDAD) > 0) {
            err.put("stock", "El stock inicial debe ser un número igual o mayor a 0.");
        }
        BigDecimal costo = Entradas.dinero(d.get("costo"));
        if (costo == null) {
            err.put("costo", "El costo unitario debe ser un número igual o mayor a 0.");
        }
        BigDecimal alerta = null;
        String alertaTxt = Entradas.texto(d.get("alertaMinima"));
        if (alertaTxt != null && !alertaTxt.isEmpty()) {
            alerta = Entradas.dinero(alertaTxt);
            if (alerta == null) {
                err.put("alertaMinima", "El nivel mínimo debe ser un número igual o mayor a 0.");
            }
        }
        String sku = Entradas.texto(d.get("sku"));
        if (sku != null && !sku.isEmpty() && !sku.matches("[A-Za-z0-9_-]{1,45}")) {
            err.put("sku", "El código solo admite letras, números, guion y guion bajo (máx. 45).");
        }
        String prov = Entradas.texto(d.get("proveedor"));
        if (prov != null && prov.length() > 100) {
            err.put("proveedor", "Máximo 100 caracteres.");
        }
        if (!err.isEmpty()) {
            throw ApiException.invalido(err);
        }

        if (sku == null || sku.isEmpty()) {
            sku = siguienteSku();
        } else if (materiales.existsByCodigo(sku)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe un insumo con el código " + sku + ".", "SKU_EXISTS",
                    Map.of("sku", "Código repetido."));
        }

        final String nombreCat = categoria;
        CategoriaMaterial cat = categorias.findByNombreCategoriaIgnoreCase(nombreCat)
                .orElseGet(() -> categorias.save(CategoriaMaterial.builder().nombreCategoria(nombreCat).build()));

        Proveedor proveedor = null;
        if (prov != null && !prov.isEmpty() && !"Por asignar".equalsIgnoreCase(prov)) {
            final String nombreProv = prov;
            proveedor = proveedores.findFirstByNombreIgnoreCase(nombreProv)
                    .orElseGet(() -> proveedores.save(Proveedor.builder().nombre(nombreProv).build()));
        }

        Material m = materiales.save(Material.builder().codigo(sku).nombreMaterial(nombre).categoriaMaterial(cat)
                .unidad(unidad).costoUnitario(costo).stockMinimo(alerta).proveedor(proveedor).activo(true).build());

        if (stock.signum() > 0) {
            movimientos.save(MovimientoMaterial.builder().material(m).tipo(TipoMovimiento.INICIAL).cantidad(stock)
                    .costoUnitario(costo).usuario(admin(idUsuario)).fechaHora(LocalDateTime.now(Fechas.ZONA))
                    .nota("Stock inicial al registrar el insumo").build());
        }
        return aMapa(m, stock);
    }

    /** "Eliminar" = ocultar: el historial de consumos y los reportes no se pierden. */
    @Transactional
    public void eliminar(String sku) {
        Material m = materiales.buscarPorCodigo(sku).filter(x -> Boolean.TRUE.equals(x.getActivo()))
                .orElseThrow(() -> ApiException.noEncontrado("Insumo no encontrado."));
        m.setActivo(false);
        materiales.save(m);
    }

    /* ------------------------------ Consumos ------------------------------ */

    @Transactional(readOnly = true)
    public List<Map<String, Object>> consumos(LocalDate desde, LocalDate hasta) {
        List<Map<String, Object>> r = new ArrayList<>();
        for (MovimientoMaterial mv : movimientos.entre(TipoMovimiento.CONSUMO, desde.atStartOfDay(),
                hasta.plusDays(1).atStartOfDay())) {
            r.add(consumoAMapa(mv));
        }
        return r;
    }

    @Transactional
    public Map<String, Object> registrarConsumo(Map<String, Object> d, Long idUsuario) {
        Map<String, String> err = new LinkedHashMap<>();
        String sku = Entradas.texto(d.get("sku"));
        if (sku == null || sku.isEmpty()) {
            err.put("sku", "Selecciona un material.");
        }
        BigDecimal cantidad = Entradas.dinero(d.get("cantidad"));
        if (cantidad == null || cantidad.signum() <= 0 || cantidad.compareTo(TOPE_CANTIDAD) > 0) {
            err.put("cantidad", "Ingresa una cantidad mayor a 0.");
        }
        LocalDate fecha = null;
        try {
            fecha = Fechas.leer(d.get("fecha"), "fecha");
            if (fecha.isAfter(Fechas.hoy())) {
                err.put("fecha", "La fecha no puede ser futura.");
            }
        } catch (ApiException e) {
            err.putAll(e.getErrors());
        }
        String nota = Entradas.texto(d.get("nota"));
        if (nota != null && nota.length() > 255) {
            err.put("nota", "Máximo 255 caracteres.");
        }
        if (!err.isEmpty()) {
            throw ApiException.invalido(err);
        }

        Pedido pedido = null;
        String codPedido = Entradas.texto(d.get("pedidoId"));
        if (codPedido != null && !codPedido.isEmpty()) {
            pedido = pedidos.findByCodigo(codPedido)
                    .orElseThrow(() -> ApiException.invalido("El pedido no existe.", "pedidoId"));
        }

        Material m = materiales.bloquearPorCodigo(sku)
                .orElseThrow(() -> ApiException.invalido("El material no existe o fue eliminado.", "sku"));
        BigDecimal disponible = movimientos.stockDe(m);
        if (cantidad.compareTo(disponible) > 0) {
            throw ApiException.invalido("No hay suficiente stock: disponible " + disponible.stripTrailingZeros()
                    .toPlainString() + " " + m.getUnidad() + ".", "cantidad");
        }

        LocalDateTime cuando = fecha.equals(Fechas.hoy()) ? LocalDateTime.now(Fechas.ZONA) : fecha.atTime(12, 0);
        MovimientoMaterial mv = movimientos.save(MovimientoMaterial.builder().material(m).tipo(TipoMovimiento.CONSUMO)
                .cantidad(cantidad.negate()).costoUnitario(m.getCostoUnitario()).pedido(pedido)
                .usuario(admin(idUsuario)).fechaHora(cuando).nota(nota == null || nota.isEmpty() ? null : nota).build());

        Map<String, Object> r = consumoAMapa(mv);
        r.put("stockRestante", disponible.subtract(cantidad));
        r.put("estado", estado(m, disponible.subtract(cantidad)));
        return r;
    }

    /** Corrige un error de captura: al borrar el consumo, el stock vuelve a subir solo. */
    @Transactional
    public void eliminarConsumo(Long id) {
        MovimientoMaterial mv = movimientos.findById(id).filter(x -> x.getTipo() == TipoMovimiento.CONSUMO)
                .orElseThrow(() -> ApiException.noEncontrado("Consumo no encontrado."));
        movimientos.delete(mv);
    }

    /* ------------------------------ Internos ------------------------------ */

    private Usuario admin(Long id) {
        return usuarios.findById(id).orElseThrow(
                () -> new ApiException(HttpStatus.UNAUTHORIZED, "Inicia sesión para continuar.", "UNAUTHENTICATED", null));
    }

    private static String estado(Material m, BigDecimal stock) {
        return m.getStockMinimo() != null && stock.compareTo(m.getStockMinimo()) < 0 ? "Crítico" : "Adecuado";
    }

    private Map<String, Object> aMapa(Material m, BigDecimal stock) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("sku", m.getCodigo());
        r.put("nombre", m.getNombreMaterial());
        r.put("categoria", m.getCategoriaMaterial().getNombreCategoria());
        r.put("proveedor", m.getProveedor() == null ? "Por asignar" : m.getProveedor().getNombre());
        r.put("stock", stock);
        r.put("unidad", m.getUnidad());
        r.put("costo", m.getCostoUnitario());
        r.put("alertaMinima", m.getStockMinimo());
        r.put("estado", estado(m, stock));
        return r;
    }

    private Map<String, Object> consumoAMapa(MovimientoMaterial mv) {
        BigDecimal cantidad = mv.getCantidad().negate();
        BigDecimal costoU = mv.getCostoUnitario() == null ? BigDecimal.ZERO : mv.getCostoUnitario();
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", mv.getIdMovimiento());
        r.put("fecha", mv.getFechaHora().toLocalDate().toString());
        r.put("hora", mv.getFechaHora().format(DateTimeFormatter.ofPattern("HH:mm")));
        r.put("pedidoId", mv.getPedido() == null ? "" : mv.getPedido().getCodigo());
        r.put("sku", mv.getMaterial().getCodigo());
        r.put("nombre", mv.getMaterial().getNombreMaterial());
        r.put("unidad", mv.getMaterial().getUnidad());
        r.put("cantidad", cantidad);
        r.put("costoUnitario", costoU);
        r.put("costoTotal", cantidad.multiply(costoU));
        r.put("nota", mv.getNota() == null ? "" : mv.getNota());
        return r;
    }
}
