package com.bienestar.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class PerfilProveedorRequestDTO {

    @NotBlank(message = "Los nombres son obligatorios")
    @Size(max = 50, message = "Los nombres no pueden superar 50 caracteres")
    @Pattern(regexp = ValidationPatterns.NOMBRE, message = ValidationPatterns.NOMBRE_MESSAGE)
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios")
    @Size(max = 50, message = "Los apellidos no pueden superar 50 caracteres")
    @Pattern(regexp = ValidationPatterns.NOMBRE, message = ValidationPatterns.NOMBRE_MESSAGE)
    private String apellidos;

    @NotBlank(message = "El teléfono es obligatorio")
    @Pattern(regexp = ValidationPatterns.TELEFONO, message = ValidationPatterns.TELEFONO_MESSAGE)
    private String telefono;

    @NotBlank(message = "El título profesional es obligatorio")
    @Size(max = 120, message = "El título profesional no puede superar 120 caracteres")
    @Pattern(regexp = ValidationPatterns.TEXTO_CON_LETRAS, message = ValidationPatterns.TEXTO_CON_LETRAS_MESSAGE)
    private String tituloProfesional;

    @NotNull(message = "Los años de experiencia son obligatorios")
    @Min(value = 0, message = "La experiencia no puede ser negativa")
    @Max(value = 50, message = "La experiencia no puede superar 50 años")
    private Integer aniosExperiencia;

    @Size(max = 1000, message = "La descripción profesional no puede superar 1000 caracteres")
    private String descripcionProfesional;

    @Size(max = 500, message = "Las especialidades no pueden superar 500 caracteres")
    private String especialidades;

    @NotEmpty(message = "Selecciona al menos una zona de atención")
    @Size(max = 37, message = "No se pueden registrar más de 37 zonas")
    private List<@NotBlank(message = "Los identificadores de zona no pueden estar vacíos") @Size(max = 36, message = "El identificador de zona no es válido") String> zonasAtencionIds;
}
