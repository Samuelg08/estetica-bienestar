package com.bienestar.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClientProfileRequestDTO(
        @NotBlank(message = "Los nombres son obligatorios")
        @Size(max = 50, message = "Los nombres no pueden exceder 50 caracteres")
        @Pattern(regexp = ValidationPatterns.NOMBRE, message = ValidationPatterns.NOMBRE_MESSAGE)
        String nombres,

        @NotBlank(message = "Los apellidos son obligatorios")
        @Size(max = 50, message = "Los apellidos no pueden exceder 50 caracteres")
        @Pattern(regexp = ValidationPatterns.NOMBRE, message = ValidationPatterns.NOMBRE_MESSAGE)
        String apellidos,

        @NotBlank(message = "El teléfono es obligatorio")
        @Pattern(regexp = ValidationPatterns.TELEFONO, message = ValidationPatterns.TELEFONO_MESSAGE)
        String telefono,

        @NotBlank(message = "La dirección de atención es obligatoria")
        @Size(max = 100, message = "La dirección de atención no puede exceder 100 caracteres")
        @Pattern(regexp = ValidationPatterns.TEXTO_CON_LETRAS, message = ValidationPatterns.TEXTO_CON_LETRAS_MESSAGE)
        String direccionAtencion,

        @NotBlank(message = "El barrio o comuna es obligatorio")
        @Size(max = 50, message = "El barrio o comuna no puede exceder 50 caracteres")
        @Pattern(regexp = ValidationPatterns.TEXTO_CON_LETRAS, message = ValidationPatterns.TEXTO_CON_LETRAS_MESSAGE)
        String barrioComuna
) {
}
