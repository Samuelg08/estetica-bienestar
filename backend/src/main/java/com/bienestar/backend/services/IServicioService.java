package com.bienestar.backend.services;

import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.dto.ServicioResponseDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public interface IServicioService {
    ServicioResponseDTO registrarServicio(
            @NotNull @Valid ServicioRequestDTO request,
            @NotBlank String proveedorId
    );
}
