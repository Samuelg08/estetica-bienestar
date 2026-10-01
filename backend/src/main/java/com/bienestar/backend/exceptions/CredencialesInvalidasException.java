package com.bienestar.backend.exceptions;

public class CredencialesInvalidasException extends RuntimeException {
    public CredencialesInvalidasException() {
        super("Las credenciales no son v\u00e1lidas");
    }
}
