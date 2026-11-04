package com.bienestar.backend.services;

import com.bienestar.backend.dto.SolicitudProveedorResponseDTO;

import java.util.List;

public interface ISolicitudProveedorService {
    List<SolicitudProveedorResponseDTO> listarSolicitudesRecibidas(String proveedorId);
    SolicitudProveedorResponseDTO consultarSolicitudRecibida(String solicitudId, String proveedorId);
}
