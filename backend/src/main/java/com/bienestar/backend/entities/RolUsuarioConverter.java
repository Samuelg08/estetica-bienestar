package com.bienestar.backend.entities;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * La base de datos guarda el rol como ENUM('C','P'); en Java se usa RolUsuario.
 */
@Converter
public class RolUsuarioConverter implements AttributeConverter<RolUsuario, String> {

    @Override
    public String convertToDatabaseColumn(RolUsuario rol) {
        if (rol == null) {
            return null;
        }
        return switch (rol) {
            case CLIENTE -> "C";
            case PROVEEDOR -> "P";
        };
    }

    @Override
    public RolUsuario convertToEntityAttribute(String codigo) {
        if (codigo == null) {
            return null;
        }
        return switch (codigo) {
            case "C" -> RolUsuario.CLIENTE;
            case "P" -> RolUsuario.PROVEEDOR;
            default -> throw new IllegalArgumentException("Rol desconocido en la base de datos: " + codigo);
        };
    }
}
