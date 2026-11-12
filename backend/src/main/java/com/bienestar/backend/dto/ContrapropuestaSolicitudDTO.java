package com.bienestar.backend.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record ContrapropuestaSolicitudDTO(
        @NotNull(message = "La fecha y hora propuesta es obligatoria")
        @Future(message = "La fecha y hora propuesta debe ser en el futuro")
        @JsonAlias({"nuevaFechaHora", "fechaHoraInicio", "fechaHora", "fechaContrapropuesta"})
        LocalDateTime nuevaFechaHora,

        @Size(max = 255, message = "La nota o motivo no puede superar los 255 caracteres")
        @JsonAlias({"observaciones", "motivo", "nota"})
        String nota
) {
}
