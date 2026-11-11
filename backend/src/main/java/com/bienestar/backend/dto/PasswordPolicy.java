package com.bienestar.backend.dto;

public final class PasswordPolicy {

    public static final String REGEX = "^(?=.*\\p{L})(?=.*\\d).+$";
    public static final String MESSAGE = "La contraseña debe incluir al menos una letra y un número";

    private PasswordPolicy() {
    }
}
