package com.bienestar.backend.exceptions;

import java.util.Map;

public class ValidacionNegocioException extends RuntimeException {

    private final Map<String, String> errores;

    public ValidacionNegocioException(String mensaje, Map<String, String> errores) {
        super(mensaje);
        this.errores = Map.copyOf(errores);
    }

    public Map<String, String> getErrores() {
        return errores;
    }
}
