package com.bienestar.backend.dto;

import com.bienestar.backend.entities.RolUsuario;

public record AuthResponseDTO(
        String accessToken,
        String tokenType,
        long expiresIn,
        String id,
        String correo,
        RolUsuario rol
) {
}
