package com.bienestar.backend.services;

import com.bienestar.backend.dto.RegistroUsuarioRequestDTO;
import com.bienestar.backend.dto.RegistroUsuarioResponseDTO;

public interface IUsuarioService {
    RegistroUsuarioResponseDTO registrar(RegistroUsuarioRequestDTO request);
}
