package com.sammysports.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sammysports.model.GastoOperativo;
import com.sammysports.model.MovimientoMaterial;
import com.sammysports.model.enums.TipoMovimiento;
import com.sammysports.repository.CompraMaterialRepository;
import com.sammysports.repository.ComprobantePagoRepository;
import com.sammysports.repository.GastoOperativoRepository;
import com.sammysports.repository.MovimientoMaterialRepository;
import com.sammysports.repository.PagoRepository;

import lombok.RequiredArgsConstructor;

/**
 * Reportes: TODO se calcula en el momento con lo que ya esta guardado en MySQL
 * (pagos, gastos operativos, nomina, consumos de insumos), asi nada se desincroniza.
 *
 *  Ingresos  = pagos cobrados (abonos) NO anulados.
 *  Gastos    = gastos operativos + nomina devengada + insumos CONSUMIDOS (valorizados al costo).
 *  Ganancias = Ingresos - Gastos.
 * Las compras de material se muestran aparte y no se suman (evita contar dos veces un insumo
 * que se compra y luego se consume).
 */
@Service
@RequiredArgsConstructor
public class ReporteService {

    private static final String[] MESES = { "Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct",
            "Nov", "Dic" };

    private final PagoRepository pagos;
    private final GastoOperativoRepository gastos;
    private final ComprobantePagoRepository nomina;
    private final CompraMaterialRepository compras;
    private final MovimientoMaterialRepository movimientos;

    @Transactional(readOnly = true)
    public Map<String, Object> resumen(int cantidadMeses) {
        YearMonth fin = YearMonth.now(Fechas.ZONA);
        YearMonth inicio = fin.minusMonths(cantidadMeses - 1L);
        LocalDate desde = inicio.atDay(1);
        LocalDate hasta = fin.atEndOfMonth();
        LocalDateTime d = desde.atStartOfDay();
        LocalDateTime h = hasta.plusDays(1).atStartOfDay();

        // [ingresos, gastosOperativos, nomina, insumosConsumidos, comprasMaterial] por mes
        Map<YearMonth, BigDecimal[]> acum = new LinkedHashMap<>();
        for (int i = 0; i < cantidadMeses; i++) {
            BigDecimal[] v = new BigDecimal[5];
            java.util.Arrays.fill(v, BigDecimal.ZERO);
            acum.put(inicio.plusMonths(i), v);
        }

        for (Object[] f : pagos.ingresosEntre(d, h)) {
            sumar(acum, ((LocalDateTime) f[0]).toLocalDate(), 0, (BigDecimal) f[1]);
        }
        List<GastoOperativo> listaGastos = gastos.entre(d, h);
        for (GastoOperativo g : listaGastos) {
            sumar(acum, g.getFechaHoraGasto().toLocalDate(), 1, g.getMonto());
        }
        for (Object[] f : nomina.nominaEntre(desde, hasta)) {
            sumar(acum, (LocalDate) f[0], 2, (BigDecimal) f[1]);
        }
        for (Object[] f : compras.comprasEntre(desde, hasta)) {
            sumar(acum, (LocalDate) f[0], 4, (BigDecimal) f[1]);
        }

        // Insumos consumidos: total por mes y por material
        Map<String, Map<String, Object>> porMaterial = new LinkedHashMap<>();
        for (MovimientoMaterial mv : movimientos.entre(TipoMovimiento.CONSUMO, d, h)) {
            BigDecimal cant = mv.getCantidad().negate();
            BigDecimal costo = cant.multiply(mv.getCostoUnitario() == null ? BigDecimal.ZERO : mv.getCostoUnitario());
            sumar(acum, mv.getFechaHora().toLocalDate(), 3, costo);
            Map<String, Object> m = porMaterial.computeIfAbsent(mv.getMaterial().getCodigo(), k -> {
                Map<String, Object> x = new LinkedHashMap<>();
                x.put("sku", mv.getMaterial().getCodigo());
                x.put("nombre", mv.getMaterial().getNombreMaterial());
                x.put("unidad", mv.getMaterial().getUnidad());
                x.put("cantidad", BigDecimal.ZERO);
                x.put("costo", BigDecimal.ZERO);
                return x;
            });
            m.put("cantidad", ((BigDecimal) m.get("cantidad")).add(cant));
            m.put("costo", ((BigDecimal) m.get("costo")).add(costo));
        }

        BigDecimal tIng = BigDecimal.ZERO, tOp = BigDecimal.ZERO, tNom = BigDecimal.ZERO, tIns = BigDecimal.ZERO,
                tCom = BigDecimal.ZERO;
        List<Map<String, Object>> meses = new ArrayList<>();
        for (Map.Entry<YearMonth, BigDecimal[]> e : acum.entrySet()) {
            BigDecimal[] v = e.getValue();
            BigDecimal gastosMes = v[1].add(v[2]).add(v[3]);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("mes", e.getKey().toString());
            m.put("etiqueta", MESES[e.getKey().getMonthValue() - 1]);
            m.put("ingresos", v[0]);
            m.put("gastos", gastosMes);
            m.put("gastosOperativos", v[1]);
            m.put("nomina", v[2]);
            m.put("insumos", v[3]);
            m.put("compras", v[4]);
            m.put("utilidad", v[0].subtract(gastosMes));
            meses.add(m);
            tIng = tIng.add(v[0]);
            tOp = tOp.add(v[1]);
            tNom = tNom.add(v[2]);
            tIns = tIns.add(v[3]);
            tCom = tCom.add(v[4]);
        }
        BigDecimal tGas = tOp.add(tNom).add(tIns);

        Map<String, Object> totales = new LinkedHashMap<>();
        totales.put("ingresos", tIng);
        totales.put("gastos", tGas);
        totales.put("ganancias", tIng.subtract(tGas));
        totales.put("gastosOperativos", tOp);
        totales.put("nomina", tNom);
        totales.put("insumos", tIns);
        totales.put("compras", tCom);

        List<Map<String, Object>> ultimosGastos = new ArrayList<>();
        for (GastoOperativo g : listaGastos) {
            if (ultimosGastos.size() >= 5) {
                break;
            }
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("id", g.getIdGastoOperativo());
            x.put("titulo", g.getConcepto());
            x.put("detalle", g.getCategoriaGasto().getNombreCategoria());
            x.put("monto", g.getMonto());
            x.put("fecha", g.getFechaHoraGasto().toLocalDate().toString());
            ultimosGastos.add(x);
        }

        List<Map<String, Object>> insumos = new ArrayList<>(porMaterial.values());
        insumos.sort(Comparator.comparing((Map<String, Object> m) -> (BigDecimal) m.get("costo")).reversed());

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("desde", desde.toString());
        r.put("hasta", hasta.toString());
        r.put("totales", totales);
        r.put("meses", meses);
        r.put("ultimosGastos", ultimosGastos);
        r.put("insumos", insumos);
        return r;
    }

    private static void sumar(Map<YearMonth, BigDecimal[]> acum, LocalDate fecha, int pos, BigDecimal valor) {
        BigDecimal[] v = acum.get(YearMonth.from(fecha));
        if (v != null && valor != null) {
            v[pos] = v[pos].add(valor);
        }
    }
}
