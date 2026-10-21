package com.bienestar.backend.services;

import com.bienestar.backend.dto.CambioEstadoServicioRequestDTO;
import com.bienestar.backend.dto.ServicioRequestDTO;
import com.bienestar.backend.dto.ServicioResponseDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public interface IServicioService {
    ServicioResponseDTO registrarServicio(
            @NotNull @Valid ServicioRequestDTO request,
            @NotBlank String proveedorId
    );

    List<ServicioResponseDTO> listarServiciosPorProveedor(@NotBlank String proveedorId);

    ServicioResponseDTO consultarServicioPropio(
            @NotBlank String servicioId,
            @NotBlank String proveedorId
    );

    ServicioResponseDTO actualizarServicio(
            @NotBlank String servicioId,
            @NotNull @Valid ServicioRequestDTO request,
            @NotBlank String proveedorId
    );

    ServicioResponseDTO cambiarEstadoServicio(
            @NotBlank String servicioId,
            @NotNull @Valid CambioEstadoServicioRequestDTO request,
            @NotBlank String proveedorId
    );
}
