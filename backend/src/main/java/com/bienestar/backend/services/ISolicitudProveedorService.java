package com.bienestar.backend.services;

import com.bienestar.backend.dto.SolicitudProveedorResponseDTO;
import com.bienestar.backend.dto.PaginaResponseDTO;
import java.time.LocalDate;
import java.util.List;

public interface ISolicitudProveedorService {
    List<SolicitudProveedorResponseDTO> listarSolicitudesRecibidas(String proveedorId);
    SolicitudProveedorResponseDTO consultarSolicitudRecibida(String solicitudId, String proveedorId);
    PaginaResponseDTO<SolicitudProveedorResponseDTO> consultarAgenda(String proveedorId, LocalDate desde, LocalDate hasta, int pagina, int tamano);
}
