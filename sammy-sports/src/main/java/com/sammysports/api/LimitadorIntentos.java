package com.sammysports.api;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Limitador sencillo en memoria (se reinicia al apagar la app y no se comparte entre
 * servidores). Sirve para frenar fuerza bruta en login y codigos, y spam de cotizaciones.
 */
@Component
public class LimitadorIntentos {

    private final Map<String, Deque<Long>> eventos = new ConcurrentHashMap<>();

    /** true si ya hubo {@code max} eventos con esa clave dentro de la ventana. */
    public boolean excede(String clave, int max, Duration ventana) {
        Deque<Long> d = eventos.get(clave);
        if (d == null) {
            return false;
        }
        synchronized (d) {
            purgar(d, ventana);
            return d.size() >= max;
        }
    }

    public void registrar(String clave, Duration ventana) {
        Deque<Long> d = eventos.computeIfAbsent(clave, k -> new ArrayDeque<>());
        synchronized (d) {
            purgar(d, ventana);
            d.addLast(System.currentTimeMillis());
        }
        if (eventos.size() > 10_000) {
            eventos.clear(); // proteccion contra crecimiento sin limite
        }
    }

    public void reiniciar(String clave) {
        eventos.remove(clave);
    }

    private void purgar(Deque<Long> d, Duration ventana) {
        long limite = System.currentTimeMillis() - ventana.toMillis();
        while (!d.isEmpty() && d.peekFirst() < limite) {
            d.pollFirst();
        }
    }
}
