package com.bienestar.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record InsumoRequestDTO(
        @NotBlank(message = "El nombre del insumo es obligatorio")
        @Size(min = 3, max = 30, message = "El nombre del insumo debe tener entre 3 y 30 caracteres")
        @Pattern(regexp = ValidationPatterns.TEXTO_CON_LETRAS, message = "El nombre del insumo debe contener letras")
        String nombre
) {
    public InsumoRequestDTO {
        nombre = nombre == null ? null : nombre.trim().replaceAll("\\s+", " ");
    }
}
