package com.sammysports.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Al arrancar, consulta la base y escribe el resultado en la consola de Spring Tools. */
@Slf4j
@Component
@RequiredArgsConstructor
public class VerificadorConexion implements ApplicationRunner {

    private final DiagnosticoService diagnostico;

    @Override
    public void run(ApplicationArguments args) {
        log.info("==== Conexion a MySQL OK. Filas por tabla/vista: {}", diagnostico.conteos());
    }
}
