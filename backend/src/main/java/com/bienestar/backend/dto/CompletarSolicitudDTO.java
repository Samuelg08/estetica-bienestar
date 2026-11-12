package com.bienestar.backend.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Size;

public record CompletarSolicitudDTO(
        @Size(max = 255, message = "Las observaciones no pueden superar los 255 caracteres")
        @JsonAlias({"observaciones", "nota"})
        String observaciones
) {
}
