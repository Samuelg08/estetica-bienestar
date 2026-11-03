package com.bienestar.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InsumoRequestDTO(
        @NotBlank(message = "El nombre del insumo es obligatorio")
        @Size(max = 30, message = "El nombre del insumo no puede exceder 30 caracteres")
        String nombre
) {
}
