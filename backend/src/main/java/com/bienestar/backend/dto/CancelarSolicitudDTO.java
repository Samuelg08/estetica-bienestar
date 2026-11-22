package com.bienestar.backend.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelarSolicitudDTO(
        @NotBlank(message = "El motivo de cancelación es obligatorio")
        @Size(max = 255, message = "El motivo de cancelación no puede superar los 255 caracteres")
        @JsonAlias({"motivo", "motivoCancelacion", "razon"})
        String motivoCancelacion
) {
}

