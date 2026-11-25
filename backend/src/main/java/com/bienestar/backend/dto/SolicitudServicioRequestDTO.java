package com.bienestar.backend.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SolicitudServicioRequestDTO {

    @NotBlank(message = "El proveedor es obligatorio")
    private String proveedorId;

    @NotBlank(message = "El servicio es obligatorio")
    private String servicioId;

    @NotNull(message = "La fecha y hora son obligatorias")
    @Future(message = "La fecha de la cita debe ser futura")
    private LocalDateTime fechaHora;

    @NotBlank(message = "La dirección de atención es obligatoria")
    @Size(min = 5, max = 100, message = "La dirección debe tener entre 5 y 100 caracteres")
    @Pattern(
            regexp = "^(?=.*[\\p{L}])[\\p{L}\\p{N}\\s#.,\\-/º°]+$",
            message = "La dirección debe contener caracteres alfabéticos legibles (ej. Calle 5 # 38 - 25)"
    )
    private String direccion;

    @NotBlank(message = "El barrio o sector es obligatorio")
    @Size(min = 3, max = 50, message = "El barrio o sector debe tener entre 3 y 50 caracteres")
    @Pattern(
            regexp = "^(?=.*[\\p{L}])[\\p{L}\\p{N}\\s.,\\-/()]+$",
            message = "El barrio o sector debe contener un nombre legible"
    )
    private String barrio;

    @Size(max = 255, message = "La información complementaria no puede exceder 255 caracteres")
    private String informacionComplementaria;

    @Size(max = 255, message = "Las observaciones no pueden exceder 255 caracteres")
    private String observaciones;

    private String clienteId;
}
