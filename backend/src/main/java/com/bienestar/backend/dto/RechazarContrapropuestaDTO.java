package com.bienestar.backend.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Size;

public record RechazarContrapropuestaDTO(
        @Size(max = 255, message = "El motivo no puede superar los 255 caracteres")
        @JsonAlias({"motivo", "motivoRechazo", "motivoCancelacion"})
        String motivo
) {
}
