package com.bienestar.backend.exceptions;

public class PerfilProveedorAjenoException extends AccesoDenegadoException {

    public PerfilProveedorAjenoException() {
        super("Acceso denegado. No tienes permisos para editar este perfil.");
    }
}
