package com.bienestar.backend.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RechazarSolicitudDTO(
        @NotBlank(message = "El motivo de rechazo es obligatorio")
        @Size(max = 255, message = "El motivo de rechazo no puede superar los 255 caracteres")
        @JsonAlias({"motivo", "motivoRechazo", "razon"})
        String motivoRechazo
) {
}
