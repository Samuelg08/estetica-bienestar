package com.bienestar.backend.dto;

public final class ValidationPatterns {

    public static final String NOMBRE = "^\\s*\\p{L}[\\p{L} .'-]*$";
    public static final String NOMBRE_MESSAGE = "Debe comenzar con una letra y solo puede incluir letras, espacios, puntos, apóstrofes o guiones";

    public static final String TELEFONO = "^(?=(?:\\D*\\d){7,15}\\D*$)\\s*\\+?[0-9 ()-]{7,20}\\s*$";
    public static final String TELEFONO_MESSAGE = "El teléfono debe tener entre 7 y 15 dígitos y solo puede incluir números, +, espacios, paréntesis y guiones";

    public static final String TEXTO_CON_LETRAS = "^(?=[\\s\\S]*\\p{L})[\\s\\S]*$";
    public static final String TEXTO_CON_LETRAS_MESSAGE = "Debe contener letras, no solo números o símbolos";

    public static final String CORREO = "^\\s*[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}\\s*$";
    public static final String CORREO_MESSAGE = "El formato del correo electrónico no es válido";

    private ValidationPatterns() {
    }
}
