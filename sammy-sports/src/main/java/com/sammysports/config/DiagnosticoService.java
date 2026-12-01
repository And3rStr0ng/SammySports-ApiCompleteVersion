package com.sammysports.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sammysports.repository.*;

import lombok.RequiredArgsConstructor;

/** Cuenta filas de tablas de referencia y de las 4 vistas: si responde, la conexion funciona. */
@Service
@RequiredArgsConstructor
public class DiagnosticoService {

    private final TallaRepository tallaRepo;
    private final CategoriaRepository categoriaRepo;
    private final MetodoPagoRepository metodoPagoRepo;
    private final CategoriaGastoRepository categoriaGastoRepo;
    private final CategoriaMaterialRepository categoriaMaterialRepo;
    private final UsuarioRepository usuarioRepo;
    private final PedidoRepository pedidoRepo;
    private final VPedidoSaldoRepository pedidoSaldoRepo;
    private final VStockMaterialRepository stockRepo;
    private final VIngresosDiaRepository ingresosRepo;
    private final VResumenMensualRepository resumenRepo;

    @Transactional(readOnly = true)
    public Map<String, Long> conteos() {
        Map<String, Long> m = new LinkedHashMap<>();
        m.put("talla", tallaRepo.count());                       // esperado 4
        m.put("categorias", categoriaRepo.count());              // esperado 4
        m.put("metodospago", metodoPagoRepo.count());            // esperado 4
        m.put("categoriagasto", categoriaGastoRepo.count());     // esperado 6
        m.put("categoriasmaterial", categoriaMaterialRepo.count()); // esperado 3
        m.put("usuario", usuarioRepo.count());
        m.put("pedido", pedidoRepo.count());
        m.put("v_pedido_saldo", pedidoSaldoRepo.count());
        m.put("v_stock_material", stockRepo.count());
        m.put("v_ingresos_dia", ingresosRepo.count());
        m.put("v_resumen_mensual", resumenRepo.count());
        return m;
    }
}
