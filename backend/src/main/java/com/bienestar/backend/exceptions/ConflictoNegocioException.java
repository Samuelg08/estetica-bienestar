package com.bienestar.backend.exceptions;

import java.util.Map;

public class ConflictoNegocioException extends RuntimeException {

    private final Map<String, String> errores;

    public ConflictoNegocioException(String mensaje, Map<String, String> errores) {
        super(mensaje);
        this.errores = Map.copyOf(errores);
    }

    public Map<String, String> getErrores() {
        return errores;
    }
}
