package com.bienestar.backend.services;

import com.bienestar.backend.dto.ClientProfileRequestDTO;
import com.bienestar.backend.dto.ClientProfileResponseDTO;

public interface IClientService {
    ClientProfileResponseDTO consultarPerfil(String usuarioId);

    ClientProfileResponseDTO actualizarPerfil(String usuarioId, ClientProfileRequestDTO request);
}
