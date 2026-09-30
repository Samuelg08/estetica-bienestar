package com.bienestar.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class PerfilProveedorRequestDTO {

    @Size(max = 1000, message = "La descripción profesional no puede superar 1000 caracteres")
    private String descripcionProfesional;

    @Min(value = 0, message = "La experiencia no puede ser negativa")
    @Max(value = 80, message = "La experiencia no puede superar 80 años")
    private Integer experienciaAnios;

    @Size(max = 500, message = "Las especialidades no pueden superar 500 caracteres")
    private String especialidades;

    @Size(max = 30, message = "No se pueden registrar más de 30 zonas")
    private List<@Size(max = 120, message = "Cada zona no puede superar 120 caracteres") String> zonasAtencion;
}
