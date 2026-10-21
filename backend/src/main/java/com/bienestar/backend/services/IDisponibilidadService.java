package com.bienestar.backend.services;

import com.bienestar.backend.dto.DisponibilidadRequestDTO;
import com.bienestar.backend.dto.DisponibilidadResponseDTO;

import java.util.List;

public interface IDisponibilidadService {
    List<DisponibilidadResponseDTO> consultar(String proveedorId);

    DisponibilidadResponseDTO crear(String proveedorId, DisponibilidadRequestDTO request);

    DisponibilidadResponseDTO actualizar(String proveedorId, String disponibilidadId, DisponibilidadRequestDTO request);

    void eliminar(String proveedorId, String disponibilidadId);
}
