package com.sammysports.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sammysports.model.AdelantoNomina;
import com.sammysports.model.DetalleProduccion;
import com.sammysports.model.Empleado;
import com.sammysports.model.enums.EstadoActivo;
import com.sammysports.model.enums.EstadoAdelanto;
import com.sammysports.repository.AdelantoNominaRepository;
import com.sammysports.repository.DetalleProduccionRepository;
import com.sammysports.repository.EmpleadoRepository;

import lombok.RequiredArgsConstructor;

/**
 * Personal operativo (destajo): trabajadores, producción por unidades, adelantos y el comprobante
 * de pago que se arma con lo pendiente. Todo queda guardado en MySQL.
 */
@Service
@RequiredArgsConstructor
public class PersonalService {

    private static final BigDecimal TOPE_TARIFA = new BigDecimal("99999999.99");
    private static final BigDecimal TOPE_ADELANTO = new BigDecimal("99999999.99");

    private final EmpleadoRepository empleados;
    private final DetalleProduccionRepository produccion;
    private final AdelantoNominaRepository adelantos;

    /* ------------------------------ Lectura ------------------------------ */

    @Transactional(readOnly = true)
    public Map<String, Object> listar() {
        Map<Long, Object[]> prod = new HashMap<>();
        for (Object[] f : produccion.pendientesPorEmpleado()) {
            prod.put(((Number) f[0]).longValue(), f);
        }
        Map<Long, Object[]> adel = new HashMap<>();
        BigDecimal totalAdelantos = BigDecimal.ZERO;
        long cantidadAdelantos = 0;
        for (Object[] f : adelantos.pendientesPorEmpleado()) {
            adel.put(((Number) f[0]).longValue(), f);
        }

        List<Map<String, Object>> items = new ArrayList<>();
        for (Empleado e : empleados.findByEstadoOrderByNombreAscApellidoAsc(EstadoActivo.ACTIVO)) {
            Object[] p = prod.get(e.getIdEmpleado());
            Object[] a = adel.get(e.getIdEmpleado());
            BigDecimal bruto = p == null ? BigDecimal.ZERO : (BigDecimal) p[2];
            long unidades = p == null ? 0 : ((Number) p[1]).longValue();
            BigDecimal adelanto = a == null ? BigDecimal.ZERO : (BigDecimal) a[1];
            totalAdelantos = totalAdelantos.add(adelanto);
            cantidadAdelantos += a == null ? 0 : ((Number) a[2]).longValue();

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.getCodigo());
            m.put("nombre", nombreCompleto(e));
            m.put("documento", e.getDocumento());
            m.put("telefono", e.getTelefono());
            m.put("operacion", e.getOperacion());
            m.put("tarifa", e.getTarifaUnitaria());
            m.put("unidades", unidades);
            m.put("bruto", bruto);
            m.put("adelantos", adelanto);
            items.add(m);
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("items", items);
        r.put("totalAdelantos", totalAdelantos);
        r.put("cantidadAdelantos", cantidadAdelantos);
        return r;
    }

    /** Comprobante de un trabajador con lo que está pendiente de pago. */
    @Transactional(readOnly = true)
    public Map<String, Object> comprobante(String codigo) {
        return armarComprobante(buscar(codigo));
    }

    /** Comprobantes de todos los trabajadores activos que tienen algo pendiente (PDF por lote). */
    @Transactional(readOnly = true)
    public Map<String, Object> comprobantes() {
        List<Map<String, Object>> items = new ArrayList<>();
        for (Empleado e : empleados.findByEstadoOrderByNombreAscApellidoAsc(EstadoActivo.ACTIVO)) {
            Map<String, Object> c = armarComprobante(e);
            boolean vacio = ((List<?>) c.get("productos")).isEmpty() && ((List<?>) c.get("deducciones")).isEmpty();
            if (!vacio) {
                items.add(c);
            }
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("items", items);
        return r;
    }

    /* ------------------------------ Escritura ----------------------------- */

    @Transactional
    public Map<String, Object> crear(Map<String, Object> d) {
        Map<String, String> err = new LinkedHashMap<>();

        String nombre = Entradas.texto(d.get("nombre"));
        if (nombre == null || nombre.isEmpty()) {
            err.put("nombre", "Escribe el nombre.");
        } else if (nombre.length() > 80) {
            err.put("nombre", "Máximo 80 caracteres.");
        }
        String apellido = Entradas.texto(d.get("apellido"));
        if (apellido == null || apellido.isEmpty()) {
            err.put("apellido", "Escribe el apellido.");
        } else if (apellido.length() > 80) {
            err.put("apellido", "Máximo 80 caracteres.");
        }
        String documento = Entradas.texto(d.get("documento"));
        if (documento != null && documento.isEmpty()) {
            documento = null;
        }
        if (documento != null) {
            if (documento.length() > 30) {
                err.put("documento", "Máximo 30 caracteres.");
            } else if (empleados.existsByDocumento(documento)) {
                err.put("documento", "Ya hay un trabajador con ese documento.");
            }
        }
        String telefono = Entradas.texto(d.get("telefono"));
        if (telefono != null && telefono.isEmpty()) {
            telefono = null;
        }
        if (telefono != null && !telefono.matches("[0-9+\\-() ]{5,20}")) {
            err.put("telefono", "Teléfono no válido (solo números, + - y paréntesis).");
        }
        String operacion = Entradas.texto(d.get("operacion"));
        if (operacion == null || operacion.isEmpty()) {
            err.put("operacion", "Indica la operación (corte, costura, ensamblaje...).");
        } else if (operacion.length() > 60) {
            err.put("operacion", "Máximo 60 caracteres.");
        }
        BigDecimal tarifa = Entradas.dinero(d.get("tarifa"));
        if (tarifa == null || tarifa.compareTo(TOPE_TARIFA) > 0) {
            err.put("tarifa", "La tarifa por unidad debe ser un número igual o mayor a 0.");
        }
        if (!err.isEmpty()) {
            throw ApiException.invalido(err);
        }

        Empleado e = empleados.save(Empleado.builder()
                .codigo(siguienteCodigo()).nombre(nombre).apellido(apellido).documento(documento)
                .telefono(telefono).operacion(operacion).tarifaUnitaria(tarifa).build());
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", e.getCodigo());
        r.put("nombre", nombreCompleto(e));
        r.put("operacion", e.getOperacion());
        r.put("tarifa", e.getTarifaUnitaria());
        return r;
    }

    /** Da de baja (no borra): su historial de producción y pedidos se conserva. */
    @Transactional
    public void darDeBaja(String codigo) {
        Empleado e = buscar(codigo);
        e.setEstado(EstadoActivo.INACTIVO);
        empleados.save(e);
    }

    @Transactional
    public Map<String, Object> registrarAdelanto(String codigo, Map<String, Object> d) {
        Empleado e = buscar(codigo);
        BigDecimal monto = Entradas.dinero(d.get("monto"));
        if (monto == null || monto.signum() <= 0 || monto.compareTo(TOPE_ADELANTO) > 0) {
            throw ApiException.invalido("Ingresa un monto mayor a 0.", "monto");
        }
        adelantos.save(AdelantoNomina.builder().empleado(e).monto(monto).fechaSolicitud(Fechas.hoy())
                .estado(EstadoAdelanto.APROBADO).build());
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", e.getCodigo());
        r.put("monto", monto);
        return r;
    }

    @Transactional
    public Map<String, Object> registrarProduccion(String codigo, Map<String, Object> d) {
        Empleado e = buscar(codigo);
        Map<String, String> err = new LinkedHashMap<>();
        Integer cantidad = Entradas.entero(d.get("cantidad"), 1, 1_000_000);
        if (cantidad == null) {
            err.put("cantidad", "Las unidades deben ser un número entero mayor a 0.");
        }
        String operacion = Entradas.texto(d.get("operacion"));
        if (operacion == null || operacion.isEmpty()) {
            operacion = e.getOperacion();
        } else if (operacion.length() > 60) {
            err.put("operacion", "Máximo 60 caracteres.");
        }
        LocalDate fecha = Fechas.hoy();
        String f = Entradas.texto(d.get("fecha"));
        if (f != null && !f.isEmpty()) {
            try {
                fecha = Fechas.leer(f, "fecha");
            } catch (ApiException ex) {
                err.put("fecha", "Usa una fecha válida.");
            }
            if (fecha.isAfter(Fechas.hoy())) {
                err.put("fecha", "La fecha no puede ser futura.");
            }
        }
        if (!err.isEmpty()) {
            throw ApiException.invalido(err);
        }
        produccion.save(DetalleProduccion.builder().empleado(e).operacion(operacion).cantidadElaborada(cantidad)
                .tarifaUnitaria(e.getTarifaUnitaria()).fechaTrabajo(fecha).build());
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", e.getCodigo());
        r.put("cantidad", cantidad);
        return r;
    }

    /* ------------------------------ Internos ------------------------------ */

    private Empleado buscar(String codigo) {
        return empleados.findByCodigo(codigo == null ? "" : codigo.trim())
                .filter(e -> e.getEstado() == EstadoActivo.ACTIVO)
                .orElseThrow(() -> ApiException.noEncontrado("No se encontró el trabajador."));
    }

    private Map<String, Object> armarComprobante(Empleado e) {
        // Producción pendiente agrupada por operación y tarifa
        Map<String, Map<String, Object>> filas = new LinkedHashMap<>();
        BigDecimal ingresos = BigDecimal.ZERO;
        for (DetalleProduccion p : produccion.pendientesDe(e.getIdEmpleado())) {
            String clave = p.getOperacion() + "|" + p.getTarifaUnitaria().toPlainString();
            Map<String, Object> fila = filas.computeIfAbsent(clave, k -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("nombre", p.getOperacion());
                m.put("cantidad", 0);
                m.put("tarifa", p.getTarifaUnitaria());
                m.put("subtotal", BigDecimal.ZERO);
                return m;
            });
            BigDecimal sub = p.getTarifaUnitaria().multiply(BigDecimal.valueOf(p.getCantidadElaborada()));
            fila.put("cantidad", (Integer) fila.get("cantidad") + p.getCantidadElaborada());
            fila.put("subtotal", ((BigDecimal) fila.get("subtotal")).add(sub));
            ingresos = ingresos.add(sub);
        }
        List<Map<String, Object>> deducciones = new ArrayList<>();
        BigDecimal totalDeducciones = BigDecimal.ZERO;
        for (AdelantoNomina a : adelantos.pendientesDe(e.getIdEmpleado())) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("nombre", "Adelanto (" + a.getFechaSolicitud() + ")");
            m.put("monto", a.getMonto());
            deducciones.add(m);
            totalDeducciones = totalDeducciones.add(a.getMonto());
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", e.getCodigo());
        r.put("nombre", nombreCompleto(e));
        r.put("documento", e.getDocumento());
        r.put("cargo", e.getOperacion());
        r.put("productos", new ArrayList<>(filas.values()));
        r.put("deducciones", deducciones);
        r.put("totalIngresos", ingresos);
        r.put("totalDeducciones", totalDeducciones);
        r.put("neto", ingresos.subtract(totalDeducciones));
        return r;
    }

    private String siguienteCodigo() {
        int max = 0;
        for (String c : empleados.todosLosCodigos()) {
            if (c != null && c.matches("SS-\\d{1,6}")) {
                max = Math.max(max, Integer.parseInt(c.substring(3)));
            }
        }
        String codigo = String.format("SS-%03d", max + 1);
        if (empleados.existsByCodigo(codigo)) {
            throw new ApiException(HttpStatus.CONFLICT, "No se pudo generar el código. Intenta de nuevo.", "CONFLICT", null);
        }
        return codigo;
    }

    private static String nombreCompleto(Empleado e) {
        String ap = e.getApellido();
        return (ap == null || ap.isBlank() || ap.equals("-")) ? e.getNombre() : e.getNombre() + " " + ap;
    }
}
