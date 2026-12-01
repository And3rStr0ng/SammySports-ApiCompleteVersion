package com.sammysports.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sammysports.config.DiagnosticoService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class DiagnosticoController {

    private final DiagnosticoService diagnostico;

    /** GET http://localhost:8080/api/diagnostico -> JSON con los conteos. */
    @GetMapping("/api/diagnostico")
    public Map<String, Long> diagnostico() {
        return diagnostico.conteos();
    }
}
