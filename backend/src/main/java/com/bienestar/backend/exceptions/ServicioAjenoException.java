package com.bienestar.backend.exceptions;

public class ServicioAjenoException extends RuntimeException {

    public ServicioAjenoException() {
        super("No tienes permiso para gestionar un servicio que pertenece a otro proveedor");
    }
}
