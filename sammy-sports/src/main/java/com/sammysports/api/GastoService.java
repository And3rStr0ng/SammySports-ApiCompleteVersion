package com.sammysports.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sammysports.model.CategoriaGasto;
import com.sammysports.model.GastoOperativo;
import com.sammysports.repository.CategoriaGastoRepository;
import com.sammysports.repository.GastoOperativoRepository;
import com.sammysports.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

/** Gastos operativos (logistica, mantenimiento, marketing...): alimentan los Reportes. */
@Service
@RequiredArgsConstructor
public class GastoService {

    private final GastoOperativoRepository gastos;
    private final CategoriaGastoRepository categorias;
    private final UsuarioRepository usuarios;

    @Transactional(readOnly = true)
    public List<String> categorias() {
        List<String> r = new ArrayList<>();
        categorias.findAllByOrderByNombreCategoriaAsc().forEach(c -> r.add(c.getNombreCategoria()));
        return r;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listar(LocalDate desde, LocalDate hasta) {
        List<Map<String, Object>> r = new ArrayList<>();
        for (GastoOperativo g : gastos.entre(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay())) {
            r.add(aMapa(g));
        }
        return r;
    }

    @Transactional
    public Map<String, Object> crear(Map<String, Object> d, Long idUsuario) {
        Map<String, String> err = new LinkedHashMap<>();
        String concepto = Entradas.texto(d.get("concepto"));
        if (concepto == null || concepto.isEmpty() || concepto.length() > 150) {
            err.put("concepto", "Describe el gasto (máx. 150 caracteres).");
        }
        CategoriaGasto cat = null;
        String nombreCat = Entradas.texto(d.get("categoria"));
        if (nombreCat != null && !nombreCat.isEmpty()) {
            cat = categorias.findByNombreCategoriaIgnoreCase(nombreCat).orElse(null);
        }
        if (cat == null) {
            err.put("categoria", "Elige una categoría válida.");
        }
        BigDecimal monto = Entradas.dinero(d.get("monto"));
        if (monto == null || monto.signum() <= 0) {
            err.put("monto", "Escribe un monto mayor a 0.");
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
        if (!err.isEmpty()) {
            throw ApiException.invalido(err);
        }
        LocalDateTime cuando = fecha.equals(Fechas.hoy()) ? LocalDateTime.now(Fechas.ZONA) : fecha.atTime(12, 0);
        GastoOperativo g = gastos.save(GastoOperativo.builder().concepto(concepto).categoriaGasto(cat).monto(monto)
                .fechaHoraGasto(cuando).usuario(usuarios.findById(idUsuario).orElseThrow(
                        () -> new ApiException(HttpStatus.UNAUTHORIZED, "Inicia sesión para continuar.",
                                "UNAUTHENTICATED", null)))
                .build());
        return aMapa(g);
    }

    @Transactional
    public void eliminar(Long id) {
        GastoOperativo g = gastos.findById(id).orElseThrow(() -> ApiException.noEncontrado("Gasto no encontrado."));
        gastos.delete(g);
    }

    private static Map<String, Object> aMapa(GastoOperativo g) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", g.getIdGastoOperativo());
        r.put("concepto", g.getConcepto());
        r.put("categoria", g.getCategoriaGasto().getNombreCategoria());
        r.put("monto", g.getMonto());
        r.put("fecha", g.getFechaHoraGasto().toLocalDate().toString());
        return r;
    }
}
