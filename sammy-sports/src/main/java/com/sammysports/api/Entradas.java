package com.sammysports.api;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lectura segura de valores que llegan en el JSON (siempre se valida en el servidor). */
final class Entradas {

    static final BigDecimal MAX_DINERO = new BigDecimal("9999999999.99"); // DECIMAL(12,2)

    private Entradas() {
    }

    /** Texto sin espacios en los extremos; null si el valor no vino. */
    static String texto(Object v) {
        return v == null ? null : String.valueOf(v).trim();
    }

    /** Convierte un objeto JSON en Map (vacio si no era un objeto). */
    static Map<String, Object> mapa(Object o) {
        Map<String, Object> r = new LinkedHashMap<>();
        if (o instanceof Map<?, ?> m) {
            for (Map.Entry<?, ?> e : m.entrySet()) {
                r.put(String.valueOf(e.getKey()), e.getValue());
            }
        }
        return r;
    }

    /** Convierte un arreglo JSON en lista (vacia si no era un arreglo). */
    static List<Object> lista(Object o) {
        return (o instanceof List<?> l) ? new ArrayList<Object>(l) : new ArrayList<Object>();
    }

    private static BigDecimal parsear(Object v) {
        if (v == null) {
            return null;
        }
        String s = String.valueOf(v).trim();
        if (s.isEmpty() || s.length() > 30) {
            return null;
        }
        try {
            BigDecimal x = new BigDecimal(s);
            // evita exponentes enormes (p. ej. 1E999999999) que agotarian la memoria
            return (x.precision() - x.scale() > 13) ? null : x;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Monto >= 0 con 2 decimales; null si no es valido. */
    static BigDecimal dinero(Object v) {
        BigDecimal x = parsear(v);
        if (x == null || x.signum() < 0) {
            return null;
        }
        x = x.setScale(2, RoundingMode.HALF_UP);
        return x.compareTo(MAX_DINERO) > 0 ? null : x;
    }

    /** Entero entre min y max; null si no es valido. */
    static Integer entero(Object v, int min, int max) {
        BigDecimal x = parsear(v);
        if (x == null || x.remainder(BigDecimal.ONE).signum() != 0) {
            return null;
        }
        if (x.compareTo(BigDecimal.valueOf(min)) < 0 || x.compareTo(BigDecimal.valueOf(max)) > 0) {
            return null;
        }
        return x.intValue();
    }
}
