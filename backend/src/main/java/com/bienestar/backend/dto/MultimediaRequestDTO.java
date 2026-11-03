package com.bienestar.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MultimediaRequestDTO(
        @NotBlank(message = "El nombre del recurso es obligatorio")
        @Size(max = 50, message = "El nombre del recurso no puede exceder 50 caracteres")
        String nombre,

        @NotBlank(message = "La URL es obligatoria")
        @Size(max = 2048, message = "La URL no puede exceder 2048 caracteres")
        String url,

        @NotBlank(message = "El tipo de multimedia es obligatorio")
        @Pattern(regexp = "F|V", message = "El tipo debe ser F para foto o V para video")
        String tipo
) {
}
