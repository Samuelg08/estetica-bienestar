package com.bienestar.backend.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record DisponibilidadResponseDTO(
        String id,
        TipoDisponibilidadDTO tipo,
        DiaSemanaDTO diaSemana,
        LocalTime horaInicio,
        LocalTime horaFin,
        LocalDate fechaInicio,
        LocalDate fechaFin
) {
}
