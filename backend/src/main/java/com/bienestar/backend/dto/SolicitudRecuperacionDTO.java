package com.bienestar.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SolicitudRecuperacionDTO {
    @NotBlank(message = "El correo electrónico es obligatorio")
    @Email(regexp = ValidationPatterns.CORREO, message = ValidationPatterns.CORREO_MESSAGE)
    private String correo;
}
