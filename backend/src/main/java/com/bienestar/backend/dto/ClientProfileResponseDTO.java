package com.bienestar.backend.dto;

public record ClientProfileResponseDTO(
        String correo,
        String nombres,
        String apellidos,
        String telefono,
        String direccionAtencion,
        String barrioComuna
) {
}
