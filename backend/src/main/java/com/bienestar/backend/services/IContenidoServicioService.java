package com.bienestar.backend.services;

import com.bienestar.backend.dto.InsumoRequestDTO;
import com.bienestar.backend.dto.InsumoResponseDTO;
import com.bienestar.backend.dto.MultimediaRequestDTO;
import com.bienestar.backend.dto.MultimediaResponseDTO;
import com.bienestar.backend.dto.ReordenarMultimediaRequestDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public interface IContenidoServicioService {
    List<InsumoResponseDTO> listarInsumos(
            @NotBlank String servicioId,
            @NotBlank String proveedorId
    );

    InsumoResponseDTO agregarInsumo(
            @NotBlank String servicioId,
            @NotNull @Valid InsumoRequestDTO request,
            @NotBlank String proveedorId
    );

    void eliminarInsumo(
            @NotBlank String servicioId,
            @NotBlank String insumoId,
            @NotBlank String proveedorId
    );

    List<MultimediaResponseDTO> listarMultimedia(
            @NotBlank String servicioId,
            @NotBlank String proveedorId
    );

    MultimediaResponseDTO agregarMultimedia(
            @NotBlank String servicioId,
            @NotNull @Valid MultimediaRequestDTO request,
            @NotBlank String proveedorId
    );

    InsumoResponseDTO actualizarInsumo(
            @NotBlank String servicioId,
            @NotBlank String insumoId,
            @NotNull @Valid InsumoRequestDTO request,
            @NotBlank String proveedorId
    );

    MultimediaResponseDTO actualizarMultimedia(
            @NotBlank String servicioId,
            @NotBlank String multimediaId,
            @NotNull @Valid MultimediaRequestDTO request,
            @NotBlank String proveedorId
    );

    List<MultimediaResponseDTO> reordenarMultimedia(
            @NotBlank String servicioId,
            @NotNull @Valid ReordenarMultimediaRequestDTO request,
            @NotBlank String proveedorId
    );

    void eliminarMultimedia(
            @NotBlank String servicioId,
            @NotBlank String multimediaId,
            @NotBlank String proveedorId
    );
}
