package com.sammysports.api;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;

/** Fechas de la API: yyyy-mm-dd, siempre en hora de Colombia. */
final class Fechas {

    static final ZoneId ZONA = ZoneId.of("America/Bogota");
    private static final LocalDate MINIMA = LocalDate.of(2000, 1, 1);

    private Fechas() {
    }

    static LocalDate hoy() {
        return LocalDate.now(ZONA);
    }

    /** Fecha valida entre 2000-01-01 y 2100-12-31; ApiException 422 si no. */
    static LocalDate leer(Object v, String campo) {
        String s = Entradas.texto(v);
        if (s == null || !s.matches("\\d{4}-\\d{2}-\\d{2}")) {
            throw ApiException.invalido("Usa el formato aaaa-mm-dd.", campo);
        }
        try {
            LocalDate d = LocalDate.parse(s);
            if (d.isBefore(MINIMA) || d.getYear() > 2100) {
                throw ApiException.invalido("La fecha está fuera de rango.", campo);
            }
            return d;
        } catch (DateTimeException e) {
            throw ApiException.invalido("La fecha no es válida.", campo);
        }
    }
}
