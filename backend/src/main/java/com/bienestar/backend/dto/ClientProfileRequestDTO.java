package com.bienestar.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClientProfileRequestDTO(
        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 100, message = "El nombre completo no puede exceder 100 caracteres")
        String nombreCompleto,

        @NotBlank(message = "El teléfono es obligatorio")
        @Pattern(regexp = "^[0-9+()\\s-]{7,20}$",
                message = "El teléfono debe tener entre 7 y 20 caracteres y solo puede incluir números, +, espacios, paréntesis y guiones")
        String telefono,

        @NotBlank(message = "La dirección de atención es obligatoria")
        @Size(max = 200, message = "La dirección de atención no puede exceder 200 caracteres")
        String direccionAtencion,

        @NotBlank(message = "El barrio o comuna es obligatorio")
        @Size(max = 60, message = "El barrio o comuna no puede exceder 60 caracteres")
        String barrioComuna
) {
}
