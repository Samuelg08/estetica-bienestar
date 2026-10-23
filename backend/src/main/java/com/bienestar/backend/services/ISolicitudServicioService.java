package com.bienestar.backend.services;

import com.bienestar.backend.dto.DisponibilidadDTO;
import com.bienestar.backend.dto.ProveedorResumenDTO;
import com.bienestar.backend.dto.SolicitudServicioRequestDTO;
import com.bienestar.backend.dto.SolicitudServicioResponseDTO;

import java.util.List;

public interface ISolicitudServicioService {
    SolicitudServicioResponseDTO crearSolicitud(SolicitudServicioRequestDTO request, String usuarioAutenticadoId);
    List<ProveedorResumenDTO> listarProveedoresDisponibles();
    List<DisponibilidadDTO> consultarDisponibilidadProveedor(String proveedorId);
    List<SolicitudServicioResponseDTO> listarSolicitudesCliente(String clienteId);
    DisponibilidadDTO registrarDisponibilidad(DisponibilidadDTO dto, String proveedorId);
}
