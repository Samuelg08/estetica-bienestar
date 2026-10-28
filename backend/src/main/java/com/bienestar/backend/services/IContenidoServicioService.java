package com.bienestar.backend.services;

import com.bienestar.backend.dto.InsumoRequestDTO;
import com.bienestar.backend.dto.InsumoResponseDTO;
import com.bienestar.backend.dto.MultimediaRequestDTO;
import com.bienestar.backend.dto.MultimediaResponseDTO;

import java.util.List;

public interface IContenidoServicioService {
    List<InsumoResponseDTO> listarInsumos(String servicioId, String proveedorId);

    InsumoResponseDTO agregarInsumo(String servicioId, InsumoRequestDTO request, String proveedorId);

    void eliminarInsumo(String servicioId, String insumoId, String proveedorId);

    List<MultimediaResponseDTO> listarMultimedia(String servicioId, String proveedorId);

    MultimediaResponseDTO agregarMultimedia(String servicioId, MultimediaRequestDTO request, String proveedorId);

    void eliminarMultimedia(String servicioId, String multimediaId, String proveedorId);
}
