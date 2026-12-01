package com.sammysports.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;

/** Error "esperado" de la API: se convierte en el JSON {message, code, errors} del contrato. */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final HttpStatus status;
    private final String code;
    private final transient Map<String, String> errors;

    public ApiException(HttpStatus status, String message, String code, Map<String, String> errors) {
        super(message);
        this.status = status;
        this.code = code;
        this.errors = errors;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public Map<String, String> getErrors() {
        return errors;
    }

    /** 422 con un solo campo marcado. */
    public static ApiException invalido(String mensaje, String campo) {
        Map<String, String> e = new LinkedHashMap<>();
        e.put(campo, mensaje);
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, mensaje, "INVALID", e);
    }

    /** 422 con varios campos; el mensaje general es el primero de la lista. */
    public static ApiException invalido(Map<String, String> errores) {
        String primero = errores.values().iterator().next();
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, primero, "INVALID", errores);
    }

    public static ApiException noEncontrado(String mensaje) {
        return new ApiException(HttpStatus.NOT_FOUND, mensaje, "NOT_FOUND", null);
    }
}
