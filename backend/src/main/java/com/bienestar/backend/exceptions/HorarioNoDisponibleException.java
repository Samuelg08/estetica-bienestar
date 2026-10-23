package com.bienestar.backend.exceptions;

public class HorarioNoDisponibleException extends RuntimeException {
    public HorarioNoDisponibleException(String message) {
        super(message);
    }
}
