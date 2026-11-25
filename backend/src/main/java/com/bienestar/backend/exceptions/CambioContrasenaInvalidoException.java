package com.bienestar.backend.exceptions;

import java.util.Map;

public class CambioContrasenaInvalidoException extends RuntimeException {

    private final Map<String, String> errores;

    public CambioContrasenaInvalidoException(Map<String, String> errores) {
        super("No se pudo cambiar la contraseña");
        this.errores = Map.copyOf(errores);
    }

    public Map<String, String> getErrores() {
        return errores;
    }
}
