package com.bienestar.backend.services;

import com.bienestar.backend.dto.DisponibilidadDTO;
import com.bienestar.backend.dto.FiltroSolicitudClienteDTO;
import com.bienestar.backend.dto.PaginaResponseDTO;
import com.bienestar.backend.dto.ProveedorResumenDTO;
import com.bienestar.backend.dto.SlotHorarioDTO;
import com.bienestar.backend.dto.SolicitudServicioRequestDTO;
import com.bienestar.backend.dto.SolicitudServicioResponseDTO;

import java.time.LocalDate;
import java.util.List;

public interface ISolicitudServicioService {
    SolicitudServicioResponseDTO crearSolicitud(SolicitudServicioRequestDTO request, String usuarioAutenticadoId);
    List<ProveedorResumenDTO> listarProveedoresDisponibles();
    List<DisponibilidadDTO> consultarDisponibilidadProveedor(String proveedorId);
    List<SlotHorarioDTO> consultarSlotsDisponibles(String proveedorId, String servicioId, LocalDate fecha);
    PaginaResponseDTO<SolicitudServicioResponseDTO> consultarSolicitudesCliente(String clienteId, FiltroSolicitudClienteDTO filtro);
    SolicitudServicioResponseDTO consultarDetalleSolicitud(String solicitudId, String clienteId);
    DisponibilidadDTO registrarDisponibilidad(DisponibilidadDTO dto, String proveedorId);
}

