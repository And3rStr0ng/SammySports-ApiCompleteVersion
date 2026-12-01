package com.sammysports.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import lombok.extern.slf4j.Slf4j;

/** Convierte los errores de los controladores de com.sammysports.api al formato del contrato. */
@Slf4j
@RestControllerAdvice(basePackages = "com.sammysports.api")
public class ApiExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> api(ApiException e) {
        return respuesta(e.getStatus(), e.getMessage(), e.getCode(), e.getErrors());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> jsonInvalido(HttpMessageNotReadableException e) {
        return respuesta(HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud no es un JSON válido.", "BAD_JSON", null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integridad(DataIntegrityViolationException e) {
        log.warn("Violacion de integridad en la base de datos: {}", e.getMostSpecificCause().getMessage());
        return respuesta(HttpStatus.CONFLICT,
                "No se pudo guardar porque entra en conflicto con otro registro.", "CONFLICT", null);
    }

    private ResponseEntity<Map<String, Object>> respuesta(HttpStatus status, String mensaje, String code,
            Map<String, String> errores) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("message", mensaje);
        if (code != null) {
            cuerpo.put("code", code);
        }
        if (errores != null && !errores.isEmpty()) {
            cuerpo.put("errors", errores);
        }
        return ResponseEntity.status(status).body(cuerpo);
    }
}
