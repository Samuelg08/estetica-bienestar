package com.bienestar.backend.services;

import com.bienestar.backend.dto.PerfilProveedorRequestDTO;
import com.bienestar.backend.dto.PerfilProveedorResponseDTO;
import com.bienestar.backend.dto.ZonaAtencionResponseDTO;

import java.util.List;

public interface IPerfilProveedorService {
    PerfilProveedorResponseDTO consultar(String proveedorId);
    PerfilProveedorResponseDTO actualizar(String proveedorId, PerfilProveedorRequestDTO request);
    List<ZonaAtencionResponseDTO> consultarZonasDisponibles();
}
