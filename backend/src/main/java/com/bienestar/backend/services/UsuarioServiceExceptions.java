package com.bienestar.backend.services;

import java.util.Map;

public final class UsuarioServiceExceptions {

    private UsuarioServiceExceptions() {
    }

    public static class CorreoDuplicadoException extends RuntimeException {
        public CorreoDuplicadoException() {
            super("Ya existe una cuenta registrada con ese correo electr\u00f3nico");
        }
    }

    public static class DatosRegistroInvalidosException extends RuntimeException {
        private final Map<String, String> errores;

        public DatosRegistroInvalidosException(Map<String, String> errores) {
            super("Revisa los datos obligatorios del registro");
            this.errores = errores;
        }

        public Map<String, String> getErrores() {
            return errores;
        }
    }
}
