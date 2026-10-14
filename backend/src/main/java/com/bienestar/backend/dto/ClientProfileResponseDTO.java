package com.bienestar.backend.dto;

public record ClientProfileResponseDTO(
        String correo,
        String nombreCompleto,
        String telefono,
        String direccionAtencion,
        String barrioComuna
) {
}
