package com.sammysports.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sammysports.model.Cliente;
import com.sammysports.model.Empleado;
import com.sammysports.model.IntegrantePedido;
import com.sammysports.model.MetodoPago;
import com.sammysports.model.Pago;
import com.sammysports.model.Pedido;
import com.sammysports.model.Usuario;
import com.sammysports.model.enums.EstadoPedido;
import com.sammysports.model.enums.Posicion;
import com.sammysports.repository.ClienteRepository;
import com.sammysports.repository.EmpleadoRepository;
import com.sammysports.repository.MetodoPagoRepository;
import com.sammysports.repository.PagoRepository;
import com.sammysports.repository.PedidoRepository;
import com.sammysports.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

/**
 * Pedidos del panel admin. El "abonado" NO se guarda: es la suma de los pagos (tabla pago).
 * Para no cambiar las pantallas, un "abonado" mayor al actual en POST/PATCH se registra como
 * un pago nuevo por la diferencia (medio: "metodoPago" del cuerpo, o Efectivo por defecto).
 */
@Service
@RequiredArgsConstructor
public class PedidoService {

    private static final Set<String> TALLAS = Set.of("S", "M", "L", "XL");
    private static final Map<String, EstadoPedido> ESTADOS = Map.of(
            "activo", EstadoPedido.ACTIVO,
            "confeccion", EstadoPedido.CONFECCION,
            "listo", EstadoPedido.LISTO,
            "entregado", EstadoPedido.ENTREGADO);

    private final PedidoRepository pedidos;
    private final ClienteRepository clientes;
    private final EmpleadoRepository empleados;
    private final UsuarioRepository usuarios;
    private final PagoRepository pagos;
    private final MetodoPagoRepository metodos;

    /** Abono pedido en el cuerpo y medio de pago con el que se registra. */
    private record Solicitud(BigDecimal abonado, String metodo) {
    }

    // ------------------------------------------------------------------ lectura
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listar() {
        Map<Long, BigDecimal> abonos = new HashMap<>();
        for (Object[] fila : pagos.sumasPorPedido()) {
            abonos.put(((Number) fila[0]).longValue(), (BigDecimal) fila[1]);
        }
        List<Map<String, Object>> r = new ArrayList<>();
        for (Pedido p : pedidos.listarExcepto(EstadoPedido.ANULADO)) {
            r.add(aMapa(p, abonos.getOrDefault(p.getIdPedido(), BigDecimal.ZERO), false));
        }
        return r;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> obtener(String codigo) {
        Pedido p = buscar(codigo);
        return aMapa(p, abonado(p), true);
    }

    // ---------------------------------------------------------------- escritura
    @Transactional
    public Map<String, Object> crear(Map<String, Object> d, Long idUsuario) {
        Usuario admin = admin(idUsuario);
        Pedido p = Pedido.builder().usuario(admin).build();
        p.setFechaLimite(LocalDate.now().plusDays(7)); // igual que la planilla: 7 dias por defecto
        Solicitud s = aplicar(p, d, true);
        p = pedidos.save(p);
        p.setCodigo(String.format("ORD-%04d", p.getIdPedido()));
        ajustarAbono(p, BigDecimal.ZERO, s, admin);
        return aMapa(p, abonado(p), true);
    }

    @Transactional
    public Map<String, Object> actualizar(String codigo, Map<String, Object> d, Long idUsuario) {
        Pedido p = buscarBloqueado(codigo);
        Usuario admin = admin(idUsuario);
        BigDecimal actual = abonado(p);
        Solicitud s = aplicar(p, d, false);
        if (p.getTotal().compareTo(actual) < 0) {
            throw ApiException.invalido("El total no puede ser menor a lo ya abonado.", "total");
        }
        ajustarAbono(p, actual, s, admin);
        return aMapa(p, abonado(p), true);
    }

    /** "Eliminar" = anular (los pedidos con dinero recibido no se pierden de la contabilidad). */
    @Transactional
    public void eliminar(String codigo) {
        Pedido p = buscarBloqueado(codigo);
        if (abonado(p).signum() > 0) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Este pedido tiene pagos registrados. Anula los pagos antes de eliminarlo.", "HAS_PAYMENTS", null);
        }
        p.setEstado(EstadoPedido.ANULADO);
    }

    // -------------------------------------------------------------------- pagos
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarPagos(String codigo) {
        Pedido p = buscar(codigo);
        List<Map<String, Object>> r = new ArrayList<>();
        for (Pago pg : pagos.findByPedido_IdPedidoOrderByIdPagoDesc(p.getIdPedido())) {
            r.add(pagoAMapa(pg));
        }
        return r;
    }

    @Transactional
    public Map<String, Object> registrarPago(String codigo, Map<String, Object> d, Long idUsuario) {
        Pedido p = buscarBloqueado(codigo);
        Usuario admin = admin(idUsuario);
        BigDecimal monto = Entradas.dinero(d.get("monto"));
        if (monto == null || monto.signum() == 0) {
            throw ApiException.invalido("Escribe un monto mayor a 0.", "monto");
        }
        BigDecimal actual = abonado(p);
        BigDecimal saldo = p.getTotal().subtract(actual);
        if (monto.compareTo(saldo) > 0) {
            throw ApiException.invalido("El pago supera el saldo pendiente ($" + saldo.toPlainString() + ").", "monto");
        }
        String ref = Entradas.texto(d.get("referencia"));
        crearPago(p, monto, metodo(Entradas.texto(d.get("metodoPago"))), admin, (ref == null || ref.isEmpty()) ? null : ref);
        return aMapa(p, abonado(p), true);
    }

    @Transactional
    public Map<String, Object> anularPago(String codigo, Long idPago, Map<String, Object> d) {
        Pedido p = buscarBloqueado(codigo);
        Pago pg = pagos.findById(idPago)
                .filter(x -> x.getPedido().getIdPedido().equals(p.getIdPedido()))
                .orElseThrow(() -> ApiException.noEncontrado("No encontramos ese pago."));
        if (Boolean.TRUE.equals(pg.getAnulado())) {
            throw new ApiException(HttpStatus.CONFLICT, "Ese pago ya está anulado.", "ALREADY_VOIDED", null);
        }
        String motivo = Entradas.texto(d.get("motivo"));
        if (motivo == null || motivo.isEmpty()) {
            throw ApiException.invalido("Escribe el motivo de la anulación.", "motivo");
        }
        if (motivo.length() > 255) {
            throw ApiException.invalido("Máximo 255 caracteres.", "motivo");
        }
        pg.setAnulado(true);
        pg.setMotivoAnulacion(motivo);
        pg.setAnuladoEn(LocalDateTime.now());
        return aMapa(p, abonado(p), true);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> metodosPago() {
        List<Map<String, Object>> r = new ArrayList<>();
        for (MetodoPago m : metodos.findByActivoTrueOrderByIdMetodoPagoAsc()) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("id", m.getIdMetodoPago());
            x.put("nombre", m.getNombreMetodo());
            x.put("esEfectivo", m.getEsEfectivo());
            r.add(x);
        }
        return r;
    }

    // ------------------------------------------------------------- validaciones
    /** Copia los campos presentes en el JSON al pedido; acumula errores por campo (422). */
    private Solicitud aplicar(Pedido p, Map<String, Object> d, boolean crear) {
        Map<String, String> err = new LinkedHashMap<>();

        if (crear || d.containsKey("cliente")) {
            String nombre = Entradas.texto(d.get("cliente"));
            if (nombre == null || nombre.isEmpty()) {
                err.put("cliente", "Escribe el nombre del cliente.");
            } else if (nombre.length() > 150) {
                err.put("cliente", "Máximo 150 caracteres.");
            } else if (p.getCliente() == null || !p.getCliente().getNombre().equalsIgnoreCase(nombre)) {
                p.setCliente(clientePorNombre(nombre));
            }
        }
        if (d.containsKey("uniforme")) {
            String u = Entradas.texto(d.get("uniforme"));
            if (u == null || u.isEmpty()) {
                p.setUniforme("Uniforme Personalizado");
            } else if (u.length() > 150) {
                err.put("uniforme", "Máximo 150 caracteres.");
            } else {
                p.setUniforme(u);
            }
        }
        if (d.containsKey("notas")) {
            String n = Entradas.texto(d.get("notas"));
            if (n != null && n.length() > 2000) {
                err.put("notas", "Máximo 2000 caracteres.");
            } else {
                p.setNotasMedidas((n == null || n.isEmpty()) ? null : n);
            }
        }
        if (d.containsKey("cantidadIntegrantes")) {
            Integer c = Entradas.entero(d.get("cantidadIntegrantes"), 0, 9999);
            if (c == null) {
                err.put("cantidadIntegrantes", "Indica una cantidad entre 0 y 9999.");
            } else {
                p.setCantidad(c);
            }
        }
        if (d.containsKey("confeccionista")) {
            String c = Entradas.texto(d.get("confeccionista"));
            if (c == null || c.isEmpty() || c.equalsIgnoreCase("Sin asignar")) {
                p.setConfeccionista(null);
            } else if (c.length() > 80) {
                err.put("confeccionista", "Máximo 80 caracteres.");
            } else if (p.getConfeccionista() == null
                    || !nombreCompleto(p.getConfeccionista()).equalsIgnoreCase(c)) {
                p.setConfeccionista(empleadoPorNombre(c));
            }
        }
        if (d.containsKey("fechaLimite")) {
            String f = Entradas.texto(d.get("fechaLimite"));
            if (f == null || f.isEmpty()) {
                p.setFechaLimite(null);
            } else {
                try {
                    LocalDate fecha = LocalDate.parse(f);
                    if (fecha.isBefore(p.getFechaPedido())) {
                        err.put("fechaLimite", "No puede ser anterior a la fecha del pedido.");
                    } else {
                        p.setFechaLimite(fecha);
                    }
                } catch (DateTimeParseException e) {
                    err.put("fechaLimite", "Usa el formato aaaa-mm-dd.");
                }
            }
        }
        if (d.containsKey("estado")) {
            String e = Entradas.texto(d.get("estado"));
            EstadoPedido est = (e == null) ? null : ESTADOS.get(e.toLowerCase(Locale.ROOT));
            if (est == null) {
                err.put("estado", "Estado no válido.");
            } else {
                p.setEstado(est);
            }
        }
        if (d.containsKey("total")) {
            BigDecimal t = Entradas.dinero(d.get("total"));
            if (t == null) {
                err.put("total", "Escribe un monto válido.");
            } else {
                p.setTotal(t);
            }
        }
        BigDecimal abonadoSolicitado = null;
        if (d.containsKey("abonado")) {
            BigDecimal a = Entradas.dinero(d.get("abonado"));
            if (a == null) {
                err.put("abonado", "Escribe un monto válido.");
            } else if (a.compareTo(p.getTotal()) > 0) {
                err.put("abonado", "El abonado no puede superar el total.");
            } else {
                abonadoSolicitado = a;
            }
        }
        if (d.containsKey("jugadores")) {
            reemplazarIntegrantes(p, Entradas.lista(d.get("jugadores")), err);
        }
        if (!err.isEmpty()) {
            throw ApiException.invalido(err);
        }
        return new Solicitud(abonadoSolicitado, Entradas.texto(d.get("metodoPago")));
    }

    private void reemplazarIntegrantes(Pedido p, List<Object> lista, Map<String, String> err) {
        if (lista.size() > 300) {
            err.put("jugadores", "Máximo 300 integrantes por pedido.");
            return;
        }
        List<IntegrantePedido> nuevos = new ArrayList<>();
        int orden = 1;
        for (Object o : lista) {
            Map<String, Object> j = Entradas.mapa(o);
            String nombre = Entradas.texto(j.get("nombre"));
            if (nombre == null || nombre.isEmpty()) {
                nombre = "Sin nombre";
            }
            String numero = Entradas.texto(j.get("numero"));
            if (numero != null && numero.isEmpty()) {
                numero = null;
            }
            String camiseta = talla(j.get("camiseta"));
            String pantalon = talla(j.get("pantalon"));
            String obs = Entradas.texto(j.get("observaciones"));
            if (obs != null && (obs.isEmpty() || obs.equals("-"))) {
                obs = null;
            }
            if (nombre.length() > 150 || (numero != null && numero.length() > 4)
                    || (obs != null && obs.length() > 255)) {
                err.put("jugadores", "Fila " + orden + ": revisa el largo del nombre, número u observaciones.");
                return;
            }
            if (camiseta == null || pantalon == null) {
                err.put("jugadores", "Fila " + orden + ": las tallas válidas son S, M, L y XL.");
                return;
            }
            Posicion pos = "arquero".equalsIgnoreCase(Entradas.texto(j.get("posicion")))
                    ? Posicion.ARQUERO : Posicion.CAMPO;
            nuevos.add(IntegrantePedido.builder()
                    .pedido(p).orden(orden++).nombreJugador(nombre).numeroElegido(numero)
                    .tallaCamiseta(camiseta).tallaPantalon(pantalon).posicion(pos).observaciones(obs)
                    .build());
        }
        p.getIntegrantes().clear();
        p.getIntegrantes().addAll(nuevos);
    }

    private String talla(Object o) {
        String t = Entradas.texto(o);
        if (t == null || t.isEmpty()) {
            return "M";
        }
        t = t.toUpperCase(Locale.ROOT);
        return TALLAS.contains(t) ? t : null;
    }

    // ---------------------------------------------------------------- auxiliares
    private Pedido buscar(String codigo) {
        return pedidos.findByCodigo(codigo)
                .filter(p -> p.getEstado() != EstadoPedido.ANULADO)
                .orElseThrow(() -> ApiException.noEncontrado("No encontramos ese pedido."));
    }

    private Pedido buscarBloqueado(String codigo) {
        return pedidos.bloquearPorCodigo(codigo)
                .filter(p -> p.getEstado() != EstadoPedido.ANULADO)
                .orElseThrow(() -> ApiException.noEncontrado("No encontramos ese pedido."));
    }

    private Usuario admin(Long idUsuario) {
        if (idUsuario == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Inicia sesión para continuar.", "UNAUTHENTICATED", null);
        }
        return usuarios.findById(idUsuario).orElseThrow(
                () -> new ApiException(HttpStatus.UNAUTHORIZED, "Tu sesión ya no es válida.", "SESSION_INVALID", null));
    }

    private BigDecimal abonado(Pedido p) {
        BigDecimal s = pagos.sumaAbonado(p.getIdPedido());
        return s == null ? BigDecimal.ZERO : s;
    }

    private void ajustarAbono(Pedido p, BigDecimal actual, Solicitud s, Usuario admin) {
        if (s == null || s.abonado() == null) {
            return;
        }
        int cmp = s.abonado().compareTo(actual);
        if (cmp > 0) {
            crearPago(p, s.abonado().subtract(actual), metodo(s.metodo()), admin, "Registrado desde el panel");
        } else if (cmp < 0) {
            throw ApiException.invalido("Para bajar el abonado anula el pago equivocado.", "abonado");
        }
    }

    private void crearPago(Pedido p, BigDecimal monto, MetodoPago metodo, Usuario admin, String referencia) {
        pagos.save(Pago.builder().pedido(p).metodoPago(metodo).usuario(admin).monto(monto).referencia(referencia).build());
    }

    private MetodoPago metodo(String nombre) {
        String buscado = (nombre == null || nombre.isEmpty()) ? "Efectivo" : nombre;
        MetodoPago m = metodos.findByNombreMetodoIgnoreCase(buscado)
                .orElseThrow(() -> ApiException.invalido("Medio de pago no válido.", "metodoPago"));
        if (!Boolean.TRUE.equals(m.getActivo())) {
            throw ApiException.invalido("Ese medio de pago está desactivado.", "metodoPago");
        }
        return m;
    }

    private Cliente clientePorNombre(String nombre) {
        return clientes.findFirstByNombreIgnoreCaseOrderByIdClienteAsc(nombre)
                .orElseGet(() -> clientes.save(Cliente.builder().nombre(nombre).build()));
    }

    /**
     * La pantalla de Personal aun no esta conectada, asi que si el nombre no existe se crea un
     * empleado minimo (se completa luego). Coincide por nombre completo, nombre o codigo.
     */
    private Empleado empleadoPorNombre(String texto) {
        for (Empleado e : empleados.findAll()) {
            if (nombreCompleto(e).equalsIgnoreCase(texto) || e.getNombre().equalsIgnoreCase(texto)
                    || e.getCodigo().equalsIgnoreCase(texto)) {
                return e;
            }
        }
        long n = empleados.count() + 1;
        String codigo = String.format("SS-%03d", n);
        while (empleados.existsByCodigo(codigo)) {
            codigo = String.format("SS-%03d", ++n);
        }
        return empleados.save(Empleado.builder()
                .codigo(codigo).nombre(texto).apellido("-").operacion("Confección").build());
    }

    private static String nombreCompleto(Empleado e) {
        String ap = e.getApellido();
        return (ap == null || ap.isBlank() || ap.equals("-")) ? e.getNombre() : e.getNombre() + " " + ap;
    }

    private static String estadoPago(BigDecimal total, BigDecimal abonado) {
        if (total.signum() > 0 && abonado.compareTo(total) >= 0) {
            return "pagado";
        }
        return abonado.signum() > 0 ? "abonado" : "pendiente";
    }

    // ------------------------------------------------------------ formato JSON
    private Map<String, Object> aMapa(Pedido p, BigDecimal abonado, boolean conJugadores) {
        BigDecimal total = p.getTotal();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getCodigo());
        m.put("cliente", p.getCliente().getNombre());
        m.put("uniforme", p.getUniforme());
        m.put("notas", p.getNotasMedidas() == null ? "" : p.getNotasMedidas());
        m.put("cantidadIntegrantes", p.getCantidad());
        m.put("confeccionista", p.getConfeccionista() == null ? "Sin asignar" : nombreCompleto(p.getConfeccionista()));
        m.put("fechaPedido", p.getFechaPedido().toString());
        m.put("fechaLimite", p.getFechaLimite() == null ? null : p.getFechaLimite().toString());
        m.put("estado", p.getEstado().name().toLowerCase(Locale.ROOT));
        m.put("total", total);
        m.put("abonado", abonado);
        m.put("saldo", total.subtract(abonado).max(BigDecimal.ZERO));
        m.put("estadoPago", estadoPago(total, abonado));
        if (conJugadores) {
            List<Map<String, Object>> js = new ArrayList<>();
            for (IntegrantePedido i : p.getIntegrantes()) {
                Map<String, Object> j = new LinkedHashMap<>();
                j.put("nombre", i.getNombreJugador());
                j.put("numero", i.getNumeroElegido() == null ? "" : i.getNumeroElegido());
                j.put("camiseta", i.getTallaCamiseta());
                j.put("pantalon", i.getTallaPantalon());
                j.put("posicion", i.getPosicion() == Posicion.ARQUERO ? "Arquero" : "Jugador de Campo");
                j.put("observaciones", i.getObservaciones() == null ? "-" : i.getObservaciones());
                js.add(j);
            }
            m.put("jugadores", js);
        }
        return m;
    }

    private Map<String, Object> pagoAMapa(Pago pg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", pg.getIdPago());
        m.put("monto", pg.getMonto());
        m.put("metodo", pg.getMetodoPago().getNombreMetodo());
        m.put("fecha", pg.getFechaHoraPago().toString());
        m.put("referencia", pg.getReferencia());
        m.put("registradoPor", pg.getUsuario().getNombreCompleto());
        m.put("anulado", Boolean.TRUE.equals(pg.getAnulado()));
        m.put("motivoAnulacion", pg.getMotivoAnulacion());
        return m;
    }
}
