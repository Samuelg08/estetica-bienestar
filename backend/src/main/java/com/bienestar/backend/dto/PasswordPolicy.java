package com.bienestar.backend.dto;

public final class PasswordPolicy {

    public static final String REGEX = "^(?=.*\\p{Ll})(?=.*\\p{Lu})(?=.*\\d)\\S+$";
    public static final String MESSAGE = "La contraseña debe incluir una mayúscula, una minúscula y un número, sin espacios";

    private PasswordPolicy() {
    }
}
