package com.bienestar.backend.exceptions;

import java.time.Instant;
import java.util.Map;

public record ErrorResponseDTO(
        String timestamp,
        int status,
        String error,
        String message,
        String mensaje,
        Map<String, String> errors
) {
    public static ErrorResponseDTO of(int status, String error, String message) {
        return new ErrorResponseDTO(Instant.now().toString(), status, error, message, message, null);
    }

    public static ErrorResponseDTO ofErrors(int status, String error, String message, Map<String, String> errors) {
        return new ErrorResponseDTO(Instant.now().toString(), status, error, message, message, errors);
    }
}
