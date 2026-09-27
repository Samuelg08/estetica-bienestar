package com.bienestar.backend.services;

import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.dto.ServicioResponseDTO;

public interface IServicioService {
    ServicioResponseDTO registrarServicio(ServicioRequestDTO request, String proveedorId);
}
