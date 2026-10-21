package com.bienestar.backend.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public record DisponibilidadRequestDTO(
        @NotNull(message = "Selecciona si se trata de un horario o un periodo no disponible")
        TipoDisponibilidadDTO tipo,
        DiaSemanaDTO diaSemana,
        LocalTime horaInicio,
        LocalTime horaFin,
        LocalDate fechaInicio,
        LocalDate fechaFin
) {
}
