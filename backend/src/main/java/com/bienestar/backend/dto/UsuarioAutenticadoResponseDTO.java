package com.bienestar.backend.dto;

import com.bienestar.backend.entities.RolUsuario;

public record UsuarioAutenticadoResponseDTO(String id, String correo, RolUsuario rol) {
}
