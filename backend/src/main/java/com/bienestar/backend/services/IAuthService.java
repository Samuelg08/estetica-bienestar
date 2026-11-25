package com.bienestar.backend.services;

import com.bienestar.backend.dto.AuthResponseDTO;
import com.bienestar.backend.dto.CambiarContrasenaRequestDTO;
import com.bienestar.backend.dto.LoginRequestDTO;
import com.bienestar.backend.dto.UsuarioAutenticadoResponseDTO;

public interface IAuthService {
    AuthResponseDTO iniciarSesion(LoginRequestDTO request);

    UsuarioAutenticadoResponseDTO consultarSesion(String usuarioId);

    void cerrarSesion(String usuarioId);

    AuthResponseDTO cambiarContrasena(String usuarioId, CambiarContrasenaRequestDTO request);
}
