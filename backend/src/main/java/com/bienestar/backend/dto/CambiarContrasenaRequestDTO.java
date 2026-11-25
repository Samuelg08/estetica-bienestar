package com.bienestar.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CambiarContrasenaRequestDTO(
        @NotBlank(message = "La contraseña actual es obligatoria")
        @Size(max = 70, message = "La contraseña actual no puede exceder 70 caracteres")
        String contrasenaActual,

        @NotBlank(message = "La nueva contraseña es obligatoria")
        @Size(min = 8, max = 70, message = "La contraseña debe tener entre 8 y 70 caracteres")
        @Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE)
        String nuevaContrasena
) {
}
